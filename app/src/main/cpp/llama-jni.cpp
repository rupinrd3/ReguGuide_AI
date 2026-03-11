#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <cstring>
#include <random>
#include <android/log.h>
#include "llama.h"
#include "ggml-vulkan.h"
#include "common.h"
#include <atomic>
#include <thread>
#include <chrono>
#include <algorithm>

// ARM feature detection
#if defined(__aarch64__)
#include <sys/auxv.h>
// Define ARM hardware capabilities if not defined
#ifndef HWCAP_ASIMD
#define HWCAP_ASIMD (1 << 1)
#endif
#ifndef HWCAP_ASIMDHP
#define HWCAP_ASIMDHP (1 << 10)
#endif
#ifndef HWCAP_ASIMDDP
#define HWCAP_ASIMDDP (1 << 20)
#endif
#endif

#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, "llama-jni", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "llama-jni", __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, "llama-jni", __VA_ARGS__)

// Constants for optimization (adjust as needed)
static constexpr size_t TOKEN_BUFFER_SIZE = 128;
static constexpr int CONTEXT_SIZE = 16000;
static constexpr int MAX_BATCH_SIZE = 1200;
static constexpr int TARGET_BATCH_SIZE = 1024;
static constexpr int PENALTY_LAST_N = 64;
static constexpr float DEFAULT_MIN_P = 0.05f;
static constexpr int TARGET_TOKENS_PER_SEC = 100;

static std::atomic<bool> should_stop{false};

// Global state
static std::mutex g_mutex;
static llama_context* ctx = nullptr;
static llama_model* model = nullptr;
static std::vector<llama_token> last_tokens;
static std::chrono::steady_clock::time_point generation_start_time;
static int tokens_generated = 0;
static constexpr bool ENABLE_SPEED_MONITORING = true;

// CPU feature detection
static bool has_armv84_features = false;
static bool has_armv82_features = false;

// Utility: convert jstring to std::string
std::string jstring_to_string(JNIEnv* env, jstring jstr) {
    if (!jstr) return "";
    const char* chars = env->GetStringUTFChars(jstr, nullptr);
    std::string str(chars);
    env->ReleaseStringUTFChars(jstr, chars);
    return str;
}

// Function to detect CPU features
void detect_cpu_features() {
    #if defined(__aarch64__)
    unsigned long hwcaps = getauxval(AT_HWCAP);
    
    // Check for ARMv8.4 features (dot product)
    #ifdef HWCAP_ASIMDDP
    has_armv84_features = (hwcaps & HWCAP_ASIMDDP) != 0;
    #endif
    
    // Check for ARMv8.2 features (half-precision floating point)
    #ifdef HWCAP_ASIMDHP
    has_armv82_features = (hwcaps & HWCAP_ASIMDHP) != 0;
    #endif
    
    LOGD("CPU features detected: ARMv8.4: %d, ARMv8.2: %d", 
         has_armv84_features ? 1 : 0, 
         has_armv82_features ? 1 : 0);
    #endif
}

// Updated sample_token function: uses the new sampler API and public accessor functions.
static llama_token sample_token(llama_context* ctx, float temp, float top_p, bool use_dynamic_top_k) {
    // Get model pointer from context and then the vocabulary via the public accessor.
    const llama_model* model_ptr = llama_get_model(ctx);
    const llama_vocab* vocab = llama_model_get_vocab(model_ptr);
    const int n_vocab = llama_vocab_n_tokens(vocab);

    const float* logits = llama_get_logits(ctx);

    llama_sampler_chain_params sparams = llama_sampler_chain_default_params();
    sparams.no_perf = false; // Enable performance metrics if desired.
    llama_sampler* chain = llama_sampler_chain_init(sparams);

    // Prepare candidate tokens from logits.
    std::vector<llama_token_data> candidates;
    candidates.reserve(n_vocab);
    for (llama_token token_id = 0; token_id < n_vocab; token_id++) {
        candidates.push_back({token_id, logits[token_id], 0.0f});
    }
    llama_token_data_array candidates_p = {
        candidates.data(),
        static_cast<size_t>(candidates.size()),
        -1,
        false
    };

    // Add repetition penalty if there are recent tokens.
    if (!last_tokens.empty()) {
        const float rep_pen = 1.05f;
        const float freq_pen = 0.0f;
        const float pres_pen = 0.0f;
        llama_sampler_chain_add(chain, llama_sampler_init_penalties(PENALTY_LAST_N, rep_pen, freq_pen, pres_pen));
    }

    // Temperature and top-k/p sampling configuration.
    if (temp > 0.0f) {
        llama_sampler_chain_add(chain, llama_sampler_init_temp(temp));

        // Use dynamic or static top-k based on the setting
        if (use_dynamic_top_k) {
            int dynamic_top_k = std::max(1, static_cast<int>(50.0f / temp));
            llama_sampler_chain_add(chain, llama_sampler_init_top_k(dynamic_top_k));
            // LOGD("Using dynamic top-k: %d", dynamic_top_k);
        } else {
            // Use static value of 45 for Llama 3.2 2B Instruct
            llama_sampler_chain_add(chain, llama_sampler_init_top_k(45));
            LOGD("Using static top-k: 45");
        }

        llama_sampler_chain_add(chain, llama_sampler_init_top_p(top_p, 1));
    } else {
        // Greedy sampling.
        llama_sampler_chain_add(chain, llama_sampler_init_top_k(1));
    }
    llama_sampler_chain_add(chain, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    // Sample a token using the chain.
    llama_token token = llama_sampler_sample(chain, ctx, -1);
    llama_sampler_free(chain);
    return token;
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_reguchatai_llamaandroid_llm_LlamaManager_nativeInitialize(
    JNIEnv* env, jobject /* thiz */, jstring model_path) {

    std::lock_guard<std::mutex> lock(g_mutex);

    // Cleanup any previous state.
    if (ctx) {
        llama_free(ctx);
        ctx = nullptr;
    }
    if (model) {
        llama_model_free(model);
        model = nullptr;
    }

    // Detect CPU features first
    detect_cpu_features();

    std::string path = jstring_to_string(env, model_path);
    try {
        llama_model_params mparams = llama_model_default_params();
        mparams.vocab_only = false;
        mparams.use_mmap = true;
        mparams.n_gpu_layers = -1; // Use all possible GPU layers

        llama_context_params cparams = llama_context_default_params();
        cparams.n_ctx = CONTEXT_SIZE;
        cparams.n_batch = MAX_BATCH_SIZE;
        cparams.rope_freq_base = 10000.0f;
        cparams.rope_freq_scale = 1.0f;
        cparams.logits_all = false;
        cparams.embeddings = false;
        
        // Apply optimizations based on detected features
        if (has_armv84_features) {
            LOGD("Using ARMv8.4 optimizations for int4 model with dot product");
            cparams.n_threads = 7;
            cparams.n_threads_batch = 7;
        } else if (has_armv82_features) {
            LOGD("Using ARMv8.2 optimizations for int4 model");
            cparams.n_threads = 6;
            cparams.n_threads_batch = 6;
        } else {
            LOGD("Using basic ARM NEON optimizations");
            cparams.n_threads = 4;
            cparams.n_threads_batch = 4;
        }

        #ifdef GGML_USE_VULKAN
            LOGD("GGML_USE_VULKAN is defined: Configuring Vulkan");
            llama_sampler_chain_params sched_params = llama_sampler_chain_default_params();
            // sched_params.numa_strategy = GGML_NUMA_STRATEGY_MIRROR;
            // llama_backend_sched_init(sched_params);
        #endif



        model = llama_model_load_from_file(path.c_str(), mparams);
        if (!model) {
            LOGE("Failed to load model from %s", path.c_str());
            return JNI_FALSE;
        }

        // Create the context from model using the new initializer.
        ctx = llama_init_from_model(model, cparams);
        if (!ctx) {
            LOGE("Failed to create context");
            llama_model_free(model);
            model = nullptr;
            return JNI_FALSE;
        }

        last_tokens.clear();
        LOGD("Model and context initialized successfully");
        return JNI_TRUE;
    } catch (const std::exception& e) {
        LOGE("Exception during initialization: %s", e.what());
        return JNI_FALSE;
    }
}

JNIEXPORT void JNICALL
Java_com_reguchatai_llamaandroid_llm_LlamaManager_nativeGenerate(
    JNIEnv* env, jobject /* thiz */, jstring prompt, jfloat temperature,
    jfloat top_p, jint max_tokens, jobject callback, jboolean useDynamicTopK) {

    std::lock_guard<std::mutex> lock(g_mutex);
    if (!ctx || !model) {
        LOGE("Context or model is null");
        return;
    }

    // Add performance monitoring
    #ifdef GGML_USE_VULKAN
        LOGD("Starting generation with Vulkan enabled");
        const int n_past = llama_kv_self_n_tokens(ctx);
        const llama_model* model_ptr = llama_get_model(ctx);
        LOGD("Context info - KV cache tokens: %d", n_past);
    #endif

    std::string input = jstring_to_string(env, prompt);

    jclass callbackClass = env->GetObjectClass(callback);
    jmethodID onTokenMethod = env->GetMethodID(callbackClass, "onToken", "(Ljava/lang/String;)V");
    jmethodID onCompleteMethod = env->GetMethodID(callbackClass, "onComplete", "()V");

    try {
        const std::string promptStr = input;
        int n_past = llama_kv_self_n_tokens(ctx);

        std::vector<llama_token> tokens(CONTEXT_SIZE);
        const llama_vocab* vocab = llama_model_get_vocab(model);
        bool is_first = (n_past == 0);
        int num_tokens = llama_tokenize(vocab, input.c_str(), static_cast<int32_t>(input.size()),
                                         tokens.data(), static_cast<int32_t>(tokens.size()), is_first, true);
        if (num_tokens < 0) {
            LOGE("Tokenization failed");
            return;
        }
        tokens.resize(num_tokens);

        // Manage context window if it is nearly full.
        if (n_past + num_tokens > CONTEXT_SIZE) {
            int n_keep = CONTEXT_SIZE / 2;
            llama_kv_self_seq_rm(ctx, 0, n_past - n_keep, n_past);
            if (n_keep < static_cast<int>(last_tokens.size())) {
                last_tokens.erase(last_tokens.begin(), last_tokens.begin() + (last_tokens.size() - n_keep));
            }
        }

        // Process tokens in batches.
        for (int i = 0; i < num_tokens; i += TARGET_BATCH_SIZE) {
            int batch_size = std::min(TARGET_BATCH_SIZE, num_tokens - i);
            batch_size = (batch_size + 3) & ~3; // Align to 4 for int4
            
            #ifdef GGML_USE_VULKAN
                LOGD("Processing batch %d/%d (size: %d)", 
                    i/TARGET_BATCH_SIZE + 1, 
                    (num_tokens + TARGET_BATCH_SIZE - 1)/TARGET_BATCH_SIZE,
                    batch_size);
            #endif
                        
            llama_batch batch = llama_batch_get_one(tokens.data() + i, batch_size);
            if (llama_decode(ctx, batch) != 0) {
                LOGE("Batch decode failed at position %d", i);
                return;
            }
            
            #ifdef GGML_USE_VULKAN
                // Log batch completion
                LOGD("Batch %d completed", i/MAX_BATCH_SIZE + 1);
            #endif
        }

        last_tokens.insert(last_tokens.end(), tokens.begin(), tokens.end());
        if (last_tokens.size() > PENALTY_LAST_N * 2) {
            last_tokens.erase(last_tokens.begin(), last_tokens.begin() + PENALTY_LAST_N);
        }

        std::string buffer;
        int generated_tokens = 0;
        bool in_special_sequence = false;
        bool use_dynamic_top_k = (bool)useDynamicTopK;
        
        // Initialize timing variables
        generation_start_time = std::chrono::steady_clock::now();
        tokens_generated = 0;
        
        while (generated_tokens < max_tokens) {
            llama_token new_token = sample_token(ctx, temperature, top_p, use_dynamic_top_k);

            if (llama_vocab_is_eog(vocab, new_token) || new_token == llama_vocab_eos(vocab)) {
                LOGD("End-of-generation token encountered");
                break;
            }

            std::vector<char> token_buffer(TOKEN_BUFFER_SIZE, 0);
            int token_len = llama_token_to_piece(vocab, new_token, token_buffer.data(),
                                                  static_cast<int32_t>(token_buffer.size()), 0, true);
            if (token_len >= static_cast<int>(token_buffer.size())) {
                token_buffer.resize(token_len + 1);
                token_len = llama_token_to_piece(vocab, new_token, token_buffer.data(),
                                                  static_cast<int32_t>(token_buffer.size()), 0, true);
            }

            if (should_stop.load()) {
                should_stop.store(false);
                break;
            }

            if (token_len > 0) {
                std::string token_str(token_buffer.data(), token_len);
                if (token_str.find("###") != std::string::npos ||
                    token_str.find("**") != std::string::npos ||
                    token_str.find("```") != std::string::npos) {
                    in_special_sequence = true;
                    if (!buffer.empty() && buffer.back() != '\n')
                        buffer += '\n';
                }
                buffer += token_str;

                bool should_flush = (token_str.find("\n") != std::string::npos ||
                                     token_str.find(".") != std::string::npos ||
                                     token_str.find("!") != std::string::npos ||
                                     token_str.find("?") != std::string::npos ||
                                     token_str.find(",") != std::string::npos ||
                                     token_str.find(";") != std::string::npos ||
                                     token_str.find(":") != std::string::npos ||
                                     buffer.length() > TOKEN_BUFFER_SIZE ||
                                     in_special_sequence);

                if (should_flush && !buffer.empty()) {
                    if (buffer.find(promptStr) == 0)
                        buffer = buffer.substr(promptStr.size());
                    if (!buffer.empty()) {
                        jstring token_jstr = env->NewStringUTF(buffer.c_str());
                        env->CallVoidMethod(callback, onTokenMethod, token_jstr);
                        env->DeleteLocalRef(token_jstr);
                    }
                    buffer.clear();
                    in_special_sequence = false;
                }
            }

            last_tokens.push_back(new_token);
            if (last_tokens.size() > PENALTY_LAST_N * 2) {
                last_tokens.erase(last_tokens.begin(), last_tokens.begin() + PENALTY_LAST_N);
            }

            llama_batch batch = llama_batch_get_one(&new_token, 1);
            if (llama_decode(ctx, batch) != 0) {
                LOGE("Token decode failed");
                break;
            }

            generated_tokens++;
            tokens_generated++;
            
            // Calculate and log generation speed
            auto current_time = std::chrono::steady_clock::now();
            auto duration = std::chrono::duration_cast<std::chrono::milliseconds>(
                current_time - generation_start_time).count();
            if (duration > 0) {
                float tokens_per_second = (tokens_generated * 1000.0f) / duration;
                LOGD("Current speed: %f tokens/sec (tokens: %d, duration: %lld ms)", 
                     tokens_per_second, tokens_generated, duration);
                // Get the callback method for speed updates
                jmethodID onSpeedMethod = env->GetMethodID(callbackClass, "onSpeed", "(F)V");
                env->CallVoidMethod(callback, onSpeedMethod, tokens_per_second);
            }          
        }

        if (!buffer.empty()) {
            if (buffer.find(promptStr) == 0)
                buffer = buffer.substr(promptStr.size());
            if (!buffer.empty()) {
                jstring token_jstr = env->NewStringUTF(buffer.c_str());
                env->CallVoidMethod(callback, onTokenMethod, token_jstr);
                env->DeleteLocalRef(token_jstr);
            }
        }

        LOGD("Generated %d tokens", generated_tokens);
        env->CallVoidMethod(callback, onCompleteMethod);
    } catch (const std::exception& e) {
        LOGE("Exception during generation: %s", e.what());
    }
}

JNIEXPORT void JNICALL
Java_com_reguchatai_llamaandroid_llm_LlamaManager_nativeCleanup(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (ctx) {
        llama_free(ctx);
        ctx = nullptr;
    }
    if (model) {
        llama_model_free(model);
        model = nullptr;
    }
    last_tokens.clear();
    llama_backend_free();
    LOGD("Cleanup completed");
}

JNIEXPORT void JNICALL
Java_com_reguchatai_llamaandroid_llm_LlamaManager_nativeStopGeneration(JNIEnv*, jobject) {
    should_stop.store(true);
}

} // extern "C"
