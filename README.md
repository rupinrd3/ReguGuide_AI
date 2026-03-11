# ReguGuide AI — On-Device RBI Guidelines Assistant

[![Android](https://img.shields.io/badge/Platform-Android%2012%2B-green.svg)](https://android.com)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.0.4-purple.svg)](https://github.com/rupinrd3/ReguGuide_AI/releases)
[![Play Store](https://img.shields.io/badge/Google%20Play-ReguGuide%20AI-brightgreen)](https://play.google.com/store/apps/details?id=com.reguchatai.llamaandroid)

> ⚠️ **Disclaimer:** This app is NOT affiliated with or endorsed by the Reserve Bank of India or any government entity. It is an independent educational tool that provides information about banking regulations.

---

## What is ReguGuide AI?

ReguGuide AI is an Android app that acts as your personal assistant for understanding **Indian banking regulations and RBI guidelines**. Ask it plain-language questions about KYC requirements, credit card rules, mobile banking regulations, NBFC guidelines, Account Aggregator frameworks, priority sector lending, and more — and get clear, structured answers instantly.

**The AI runs entirely on your phone.** There is no internet connection needed to get answers, no subscription, and your questions never leave your device. Everything happens locally using a language model stored on the phone itself.

The app was built with fine-tuned versions of the **Llama 3 model family**, trained on Indian Banking Sector regulatory data. Because it uses the open GGUF model format, it can also work with **any compatible GGUF model file** — making it a versatile platform for experimenting with local AI on Android.

---

## Screenshots

<table>
  <tr>
    <td align="center"><b>Splash Screen</b></td>
    <td align="center"><b>Conversations (Light)</b></td>
    <td align="center"><b>Conversations (Dark)</b></td>
  </tr>
  <tr>
    <td><img src="images/Screenshot_20250225_150621.png" width="220"/></td>
    <td><img src="images/Screenshot_1.png" width="220"/></td>
    <td><img src="images/Screenshot_20250225_150706.png" width="220"/></td>
  </tr>
  <tr>
    <td align="center"><b>Chat Screen</b></td>
    <td align="center"><b>AI Responding (Dark Mode)</b></td>
    <td align="center"><b>Settings &amp; Parameters</b></td>
  </tr>
  <tr>
    <td><img src="images/Screenshot_2.jpg" width="220"/></td>
    <td><img src="images/Screenshot_3.png" width="220"/></td>
    <td><img src="images/Screenshot_4.jpg" width="220"/></td>
  </tr>
</table>

---

## Key Features

- **Fully offline AI** — The language model runs directly on your phone's CPU. No internet, no cloud, your data stays on your device.
- **RBI & Indian banking expertise** — Fine-tuned on Indian Banking Sector and RBI regulatory data for accurate, relevant answers.
- **Works with any GGUF model** — Not locked to the bundled model. Copy any compatible `.gguf` file to use a completely different AI model.
- **Multiple conversations** — Create and manage separate chat threads, each stored locally on your device with full history.
- **Answers stream word-by-word** — Responses appear in real time as the model generates them. A live speed indicator shows tokens per second.
- **Stop anytime** — Tap the stop button to interrupt a response mid-generation.
- **Formatted responses** — The app renders markdown — headings, bold text, numbered lists — so structured answers are easy to read.
- **Learn AI parameters hands-on** — The Settings screen lets you adjust Temperature, Top-P, Top-K, Max Response Length, and the System Role (system prompt). Tweak these live to see exactly how they affect response quality and style — a great hands-on way to understand how language models work.
- **Dark and Light theme** — Switch between themes in Settings.
- **Report incorrect content** — Flag a response for review if it seems wrong or misleading.

---

## Sample Questions to Try

```
What are the RBI guidelines for Know Your Customer (KYC) verification?

Explain the RBI Account Aggregator Framework and its objectives.

What regulatory requirements apply when launching a mobile banking service?

What are the RBI rules for credit card issuance by banks?

Summarize RBI guidelines on Non-Banking Financial Companies (NBFCs).

What is the RBI's policy on priority sector lending?
```

**Tips for better results:**
- Be specific — mention the banking area, product, or regulation name
- Spell out abbreviations (e.g., say "Know Your Customer" rather than just "KYC")
- Include context like the type of institution or product you are asking about

---

## Understanding the Settings — Hands-On AI Learning

One of the goals of this app is to let curious users understand how language model parameters affect AI output in practice. Open **Settings** (gear icon ⚙) from any screen and experiment:

### System Role (System Prompt)
This is the instruction given to the AI *before* your conversation begins — it defines the AI's persona and area of focus. The default is:

> *"You are an expert on the Indian Banking Sector and the Reserve Bank of India guidelines. Provide accurate and summarized information. Else say that you don't know the answer."*

You can edit this freely — focus it on a specific regulation type, ask it to always respond in bullet points, change the output language, or make it a general-purpose assistant. **This is the single most powerful setting** for shaping response quality and behaviour.

### Temperature
Controls how creative or varied the responses are.

| Range | Effect |
|---|---|
| **0–30%** | Focused, consistent, factual — best for regulatory queries |
| **40–60%** | Balanced — some variation in phrasing, still grounded |
| **70–100%** | Creative and varied — may drift from the topic for factual questions |

For RBI guidelines, **20–40%** gives the best results.

### Max Response Length
Sets the maximum number of tokens (roughly ¾ of a word each) the model will generate per response. 2048 gives complete, detailed answers. Reduce it for shorter summaries.

### Top P (Nucleus Sampling)
At each step, the model considers only the most probable words whose combined probability adds up to this value. 90–95% is the sweet spot — wide enough for varied phrasing, narrow enough to stay on-topic.

### Top-K Sampling Mode
Controls how many candidate words are considered at each step:

| Mode | Behaviour |
|---|---|
| **Dynamic Top-K** | Adjusts automatically with temperature: `max(1, 50 ÷ temperature)`. Higher temperature → more candidates. Recommended default. |
| **Static Top-K (45)** | Always considers exactly 45 candidate words. Good for controlled experiments with precise, factual queries. |

> **Experiment tip:** Start by editing the System Role. Then try Temperature 0.2 for a factual question, note the response, raise it to 0.7 and ask the same question — you will see the difference immediately.

---

## Compatible Models

This app is not locked to the bundled model. The inference engine ([llama.cpp](https://github.com/ggerganov/llama.cpp)) supports any quantised GGUF model. To use a different model:

1. Copy your `.gguf` file to the device
2. Update `MODEL_NAME` and `MODEL_SIZE` in `app/src/main/java/.../config/ModelConfig.kt`
3. Rebuild the app

Compatible model families include Llama 3, Mistral, Gemma, Phi, and any other model converted to the GGUF format. Smaller quantised models (Q4, Q5, Q8) in the 1–4 GB range work best given Android memory constraints.

> **Note:** The app currently runs inference on **CPU only**. GPU (Vulkan) acceleration is compiled off. On a modern mid-range Android phone with an ARMv8.2+ processor, expect **8–15 tokens per second** with a 2B Q8 model.

---

## Installing the App

### Option 1 — Google Play Store (recommended)
The model file is delivered automatically. No manual setup needed.

[<img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" width="200"/>](https://play.google.com/store/apps/details?id=com.reguchatai.llamaandroid)

### Option 2 — Sideload the APK (without Play Store)

When installing the APK directly, the model file is **not bundled** inside the APK — you need to copy it manually after installation:

1. Enable "Install from unknown sources" in your Android device settings
2. Install the APK on your Android 12+ device
3. Obtain the model file `final_model_q8.gguf`
4. Copy the model to the app's private files directory using `adb`:
   ```bash
   adb push final_model_q8.gguf /data/data/com.reguchatai.llamaandroid/files/
   ```
   Alternatively use a file manager app that has access to `/data/data/`.
5. Launch the app — it detects the model file and initialises automatically

---

## Architecture

### How the app works end-to-end

```
Your question
     │
     ▼
 ChatViewModel  ──►  ChatRepository  ──►  LlamaManager (Kotlin)
                           │                      │
                     Room Database          llama-jni.cpp  (C++ / JNI)
                     (chat history)               │
                                           llama.cpp  (native library)
                                                  │
                                          CPU inference — 100% on-device
                                                  │
                                    Answer streams token-by-token back to UI
```

### App startup flow

```
Launch
  └─ Splash screen  (RD logo animation — model load begins in parallel)
       └─ Terms of Use consent  (first run only)
            └─ Welcome screen   (first run only — usage tips and sample queries)
                 └─ Conversations list  ◄── main screen
                      ├─ + New Chat  ──►  Chat screen
                      └─ ⚙ Settings  ──►  Settings screen
```

### Key design decisions

- **Single Activity** with Jetpack Compose Navigation — all screens are Compose composables navigated via a `NavHost`
- **Manual dependency injection** — `LlamaApplication` holds all singletons as `lazy` properties; ViewModels access them via `getApplication<LlamaApplication>()`
- **Conversation isolation** — switching between chats fully reinitialises the native model context to prevent one conversation's history leaking into another
- **Streaming output** — tokens are buffered until a sentence boundary character (`.`, `,`, `?`, newline) or markdown delimiter is detected, then flushed to the UI for smooth word-by-word display
- **Model delivery** — `ModelProviderFactory` selects `AssetPackProvider` (dev / local file) or `ProdModelProvider` (Google Play Asset Delivery) based on `ModelConfig.DEV_MODE`

---

## Source Code Structure

```
app/src/main/
├── AndroidManifest.xml
│
├── cpp/                                       Native C++ layer
│   ├── CMakeLists.txt                         Build config: compiles llama-jni.cpp,
│   │                                          links ggml/llama/common, sets CPU flags
│   ├── llama-jni.cpp                          JNI bridge — the core C++ inference file.
│   │                                          Implements nativeInitialize, nativeGenerate,
│   │                                          nativeStopGeneration, nativeCleanup
│   ├── include/                               llama.cpp public C headers
│   │   ├── llama.h                            Main llama.cpp API (model load, context, decode)
│   │   ├── llama-cpp.h
│   │   ├── ggml.h                             GGML tensor library core
│   │   ├── ggml-alloc.h                       Tensor memory allocator
│   │   ├── ggml-backend.h                     Backend abstraction (CPU / GPU)
│   │   ├── ggml-blas.h                        BLAS acceleration interface
│   │   ├── ggml-cpu.h                         CPU backend
│   │   ├── ggml-cpp.h                         C++ wrappers
│   │   ├── ggml-kompute.h                     Kompute GPU backend header
│   │   └── ggml-vulkan.h                      Vulkan GPU backend header (compiled off)
│   └── llama/lib/arm64-v8a/                   Pre-built llama.cpp shared libraries
│       ├── libggml.so
│       ├── libggml-base.so
│       ├── libggml-cpu.so
│       └── libllama.so
│
└── java/com/reguguideai/llamaandroid/
    │
    ├── LlamaApplication.kt                    Application class. Owns all singletons as
    │                                          lazy properties: LlamaManager, ChatRepository,
    │                                          SettingsManager, CacheManager, PerformanceMonitor,
    │                                          FirebaseFeedbackManager, ErrorHandler
    │
    ├── MainActivity.kt                        Single Activity. Manages app startup state
    │                                          machine: splash → consent → welcome → nav.
    │                                          Handles model init with 90 s timeout.
    │
    ├── config/
    │   └── ModelConfig.kt                     Central config file. All inference constants:
    │                                          model name/size, context size, temperature,
    │                                          thread counts, memory thresholds, dev mode flag.
    │                                          Edit this to adapt the app to a different model.
    │
    ├── llm/                                   On-device LLM engine layer
    │   ├── LlamaManager.kt                    Core Kotlin class. Manages JNI calls, model
    │   │                                      lifecycle, conversation context switching.
    │   │                                      Switching chats triggers full cleanup + reinit
    │   │                                      to prevent context leakage.
    │   ├── LlamaCallback.kt                   Interface for streaming: onToken(String),
    │   │                                      onComplete(), onError(Throwable), onSpeed(Float)
    │   ├── ModelProviderFactory.kt            Creates AssetPackProvider (DEV_MODE=true) or
    │   │                                      ProdModelProvider (DEV_MODE=false)
    │   ├── ModelManager.kt                    High-level model lifecycle wrapper
    │   ├── ModelState.kt                      Sealed class: NotInstalled / Downloading /
    │   │                                      Ready(path) / Error(message)
    │   ├── AssetPackProvider.kt               Loads model from :modelpack local asset (dev)
    │   ├── ProdModelProvider.kt               Loads model via Google Play Asset Delivery
    │   ├── AssetDeliveryManager.kt            Handles Play Asset Delivery download and
    │   │                                      progress reporting
    │   └── model/
    │       └── ModelInitializer.kt            Validates model file size, waits up to 90 s
    │                                          for file to be ready, triggers nativeInitialize
    │
    ├── data/                                  Data persistence layer
    │   ├── AppPreferences.kt                  First-launch flag stored via DataStore
    │   ├── AppSettingsPreferences.kt          App-wide preferences (theme, etc.)
    │   ├── ConsentManager.kt                  Tracks Terms of Use acceptance via DataStore
    │   ├── DataStoreUtils.kt                  Helper extensions for DataStore operations
    │   └── db/
    │       ├── ChatDatabase.kt                Room database, version 2, singleton
    │       ├── dao/
    │       │   ├── ChatDao.kt                 Queries: getAllChats (Flow), insert, delete,
    │       │   │                              update title and lastMessage
    │       │   └── MessageDao.kt              Queries: getMessagesForChat (Flow), insert,
    │       │                                  update content (for streaming)
    │       └── entity/
    │           ├── Chat.kt                    Chat thread: id, title, lastMessage, timestamp
    │           ├── Message.kt                 Message: id, chatId, content, isUserMessage,
    │           │                              timestamp
    │           └── ChatWithMessages.kt        Room @Relation combining Chat + List<Message>
    │
    ├── data/repository/
    │   ├── Chat.kt                            Chat domain model (used above the DB layer)
    │   └── ChatRepository.kt                  Single source of truth. Exposes Flow-based
    │                                          APIs. Coordinates Room ↔ LlamaManager.
    │                                          Handles createNewChat, saveMessage,
    │                                          processUserMessage, saveAssistantResponse,
    │                                          startConversation, stopGeneration, cleanup.
    │
    ├── ui/
    │   ├── chat/
    │   │   ├── ChatScreen.kt                  Main chat Compose screen. Message list
    │   │   │                                  (LazyColumn), input field, live speed badge,
    │   │   │                                  stop button, overflow menu (Clear / Instructions
    │   │   │                                  / Terms of Use / Report Content).
    │   │   ├── ChatViewModel.kt               Manages message flow, model init, streaming
    │   │   │                                  callback wiring, generation lifecycle, memory
    │   │   │                                  checks, report submission.
    │   │   ├── ChatUiState.kt                 Immutable UI state: messages, inputText,
    │   │   │                                  isGenerating, generationSpeed, modelState,
    │   │   │                                  error, downloadProgress, activeExecutionId.
    │   │   ├── LoadingIndicator.kt            Composable shown while model is initialising
    │   │   └── MockApplication.kt             Stub Application for Compose IDE preview
    │   │
    │   ├── conversations/
    │   │   ├── ConversationListScreen.kt      List of saved chat threads. Each card shows
    │   │   │                                  query preview, response preview, timestamp.
    │   │   │                                  Supports delete with confirmation dialog.
    │   │   └── ConversationListViewModel.kt   Loads chats from Room as a Flow, handles delete
    │   │
    │   ├── components/                        Reusable Compose UI building blocks
    │   │   ├── CommonUI.kt                    LlamaTopBar, ErrorView — shared across screens
    │   │   ├── Animations.kt                  Shared animation specs and transition helpers
    │   │   ├── RDLoadingAnimation.kt          Animated "RD" splash screen logo (ripple effect)
    │   │   ├── RippleEffect.kt                Custom ripple touch feedback composable
    │   │   ├── MarkdownText.kt                Renders markdown in assistant messages:
    │   │   │                                  bold (**text**), headers (###), lists, code
    │   │   ├── WelcomeScreen.kt               First-run screen: app purpose, disclaimer,
    │   │   │                                  usage tips, sample queries, Get Started button
    │   │   ├── TermsOfUseDialog.kt            Terms of Use consent dialog (first launch gate)
    │   │   ├── InstructionsDialog.kt          In-app usage instructions (from chat menu)
    │   │   ├── ReportDialog.kt                Dialog to flag a response as incorrect/harmful;
    │   │   │                                  submits to Firebase Firestore
    │   │   ├── LoadingState.kt                Generic loading state Composable
    │   │   ├── DownloadProgressBar.kt         Circular progress + byte count for model download
    │   │   ├── ModelDownloadScreen.kt         Full-screen model download progress view
    │   │   └── ErrorAwareComponents.kt        Composables that handle and display error states
    │   │
    │   └── theme/
    │       ├── Color.kt                       App colour palette — light and dark variants,
    │       │                                  including UserMessage bubble colours
    │       ├── Theme.kt                       Material 3 LlamaAndroidTheme definition;
    │       │                                  isLight() extension on ColorScheme
    │       └── Type.kt                        Typography scale (headline, body, label)
    │
    ├── settings/
    │   ├── SettingsScreen.kt                  Settings Compose screen. Three sections:
    │   │                                      App Settings (Dark Mode), Model Settings
    │   │                                      (System Role, Temperature, Max Tokens, Top-P,
    │   │                                      Top-K mode), Performance (placeholder).
    │   ├── SettingsViewModel.kt               Handles SettingsEvent, persists via
    │   │                                      SettingsManager, exposes settings StateFlow
    │   ├── SettingsState.kt                   LlamaSettings data class + SettingsEvent
    │   │                                      sealed class (UpdateTemperature, UpdateTopP,
    │   │                                      UpdateSystemRole, ResetToDefaults, etc.)
    │   └── SettingsManager.kt                 Reads/writes all settings to DataStore
    │
    ├── navigation/
    │   ├── LlamaNavigation.kt                 NavHost wiring: Conversations, Chat(chatId),
    │   │                                      Settings routes. Passes ViewModels to screens.
    │   ├── NavDestination.kt                  Route definitions as sealed class
    │   ├── NavigationState.kt                 Holds current navigation state
    │   ├── NavigationStateHandler.kt          Processes navigation state transitions
    │   └── NavigationViewModel.kt             Manages navigation state; clears on destroy
    │
    ├── model/                                 Domain model layer (above data layer)
    │   ├── ChatConfig.kt                      Per-chat configuration (system role, params)
    │   ├── ModelManager.kt                    Interface defining model operations
    │   ├── ModelManagerImpl.kt                Implements ModelManager interface
    │   ├── ModelPreferences.kt                Stores model-specific user preferences
    │   ├── ModelRepository.kt                 Repository for model metadata and state
    │   └── ModelResult.kt                     Sealed wrapper for model operation outcomes
    │
    ├── di/
    │   ├── AppModule.kt                       Manual DI: factory methods for ChatDatabase,
    │   │                                      LlamaManager, ChatRepository, Json instance
    │   └── ServiceLocator.kt                  Locates singleton services for ViewModel use
    │
    ├── error/
    │   ├── ErrorHandler.kt                    Centralised error handler: logs, categorises,
    │   │                                      reports errors to Firebase or local UI
    │   └── ErrorHandling.kt                   AppError sealed class: ModelError, ResourceError,
    │                                          NavigationError, StateError, GeneralError
    │
    ├── feedback/
    │   └── FirebaseFeedbackManager.kt         Submits content reports to Firebase Firestore
    │
    ├── performance/
    │   ├── PerformanceMonitor.kt              Monitors memory/battery; fires PerformanceAlert
    │   │                                      (LowMemory, HighMemoryUsage, HighBatteryUsage)
    │   ├── BatteryOptimizer.kt                Battery-aware behaviour + WakeLock management
    │   └── LoadingOptimizer.kt                Preloads resources to reduce first-launch delay
    │
    ├── cache/
    │   └── CacheManager.kt                    In-memory and disk cache; cleared on low memory
    │
    └── util/
        └── Result.kt                          Generic sealed class: Success<T> / Error / Loading
```

---

## Building from Source

### Prerequisites

| Tool | Version / Notes |
|---|---|
| **Android Studio** | Hedgehog (2023.1.1) or later — [download](https://developer.android.com/studio) |
| **Android NDK** | `29.0.13113456` — install via Android Studio → SDK Manager → SDK Tools → NDK (Side by side) |
| **CMake** | `3.22.1` — install via Android Studio → SDK Manager → SDK Tools → CMake |
| **JDK** | 17 (bundled with Android Studio Hedgehog+) |
| **Minimum device** | Android 12 (API 31), ARM64 (`arm64-v8a`) or x86_64 |

### Step 1 — Clone the repository

```bash
git clone https://github.com/rupinrd3/ReguGuide_AI.git
cd ReguGuide_AI
```

### Step 2 — Add the llama.cpp source

The native inference engine is not bundled in this repo. Clone it into the expected directory:

```bash
git clone https://github.com/ggerganov/llama.cpp \
    app/src/main/cpp/llama.cpp
```

`CMakeLists.txt` expects the llama.cpp source at `app/src/main/cpp/llama.cpp/`. Any recent version is compatible with the JNI API in `llama-jni.cpp`.

### Step 3 — Open in Android Studio

1. Launch Android Studio
2. **File → Open** → select the cloned folder
3. Android Studio will sync Gradle automatically (this may take a few minutes on first open)
4. If prompted, install missing SDK components (NDK `29.0.13113456`, CMake `3.22.1`) through the SDK Manager link in the sync notification

### Step 4 — Add Firebase config *(optional)*

`google-services.json` is excluded from the repo because it contains an API key. Without it the app builds and runs fine, but Firebase Analytics will log errors and the content reporting feature will not work.

To enable Firebase:
1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Register the Android app with package name `com.reguchatai.llamaandroid`
3. Download `google-services.json` → place at `app/google-services.json`

A placeholder template showing the required structure is at `app/google-services.json.example`.

### Step 5 — Add the model file

The GGUF model (~1.2 GB) is not stored in the repo. For a debug build using the local asset provider:

1. Obtain `final_model_q8.gguf`
2. Place it at `modelpack/src/main/assets/final_model_q8.gguf`
3. Confirm `ModelConfig.DEV_MODE = true` in `config/ModelConfig.kt` (already the default)

### Step 6 — Build and run

Press **Run ▶** in Android Studio, or from the terminal:

```bash
# Debug build
./gradlew assembleDebug

# Install debug APK on connected device
./gradlew installDebug

# Unit tests
./gradlew test

# Instrumented tests (requires connected device or emulator)
./gradlew connectedAndroidTest
```

### Release signing

```bash
cp app/keystore.properties.example app/keystore.properties
# Fill in keystore path, passwords, and alias in app/keystore.properties
./gradlew assembleRelease
```

`keystore.properties` is gitignored and must never be committed.

---

## Native CPU Inference and Optimisations

All inference runs on **CPU only** using [llama.cpp](https://github.com/ggerganov/llama.cpp) compiled as a native Android shared library. Vulkan GPU acceleration is intentionally disabled — mobile GPUs have limited memory and inconsistent Vulkan driver support across Android devices. CPU inference with llama.cpp is reliable and fast enough for a 2B model.

### Compiler optimisations (`CMakeLists.txt`)

| Flag | What it does |
|---|---|
| **`-O3`** | Maximum compiler optimisation level — enables aggressive loop unrolling, function inlining, and automatic vectorisation for the fastest possible code |
| **`-march=armv8.2-a+fp16+simd`** | Targets ARMv8.2 architecture with half-precision float (`fp16`) and SIMD vector extensions — allows the processor to compute multiple matrix values in a single instruction |
| **`-ftree-vectorize`** | Auto-vectorisation — the compiler rewrites scalar loops as SIMD vector loops, dramatically increasing the arithmetic throughput of transformer matrix multiplications |
| **`-fno-finite-math-only`** | Preserves correct IEEE 754 floating-point behaviour — prevents the compiler from making unsafe assumptions about NaN/Infinity that would corrupt model outputs |
| **`-msse4.1 -msse3`** *(x86_64 only)* | Enables SSE3/SSE4.1 SIMD on x86 emulators, giving the same vectorisation benefits as NEON on ARM |
| **`-DGGML_USE_NEON`** | Activates ARM NEON intrinsic paths in the GGML library — optimised routines for loading and computing with 4-bit and 8-bit quantised weights |

### Runtime adaptations

| Feature | How it works |
|---|---|
| **Runtime CPU detection** | At startup, `getauxval(AT_HWCAP)` checks whether the device supports ARMv8.4 dot-product (e.g. Snapdragon 8 Gen 1+) or ARMv8.2 half-precision (e.g. Snapdragon 845+). Thread count is set to 7 / 6 / 4 accordingly. |
| **OpenMP multi-threading** | Transformer matrix multiplications are parallelised across all available CPU cores via OpenMP. `libomp.so` is bundled in `jniLibs` for portability. |
| **Batched prompt processing** | Input tokens are processed in batches of up to 1024 with 4-byte alignment (`(size + 3) & ~3`) for efficient SIMD memory access. |
| **KV cache management** | When the context approaches the 16 000 token limit the oldest half is evicted, allowing very long conversations without crashing. |
| **Dynamic Top-K sampling** | Candidate pool size = `max(1, 50 ÷ temperature)` — reduces per-token sampling cost at lower temperatures. |

---

## Key Configuration (`config/ModelConfig.kt`)

All model and inference constants live here — edit this file to adapt the app to a different model:

| Constant | Default | Description |
|---|---|---|
| `DEV_MODE` | `true` | `true` → load from local asset pack; `false` → Play Asset Delivery |
| `MODEL_NAME` | `final_model_q8.gguf` | Filename expected in assets |
| `MODEL_SIZE` | 1,288,490,188 B | Used to verify the file is complete before loading |
| `CONTEXT_SIZE` | 16,000 tokens | KV cache — maximum total conversation length |
| `MAX_RESPONSE_TOKENS` | 2,048 | Maximum tokens per response (adjustable in Settings) |
| `DEFAULT_TEMPERATURE` | 0.3 | Starting temperature |
| `DEFAULT_TOP_P` | 0.90 | Starting Top-P |
| `NUM_THREADS` | 6 | Base thread count (overridden by runtime CPU detection) |
| `BATCH_SIZE` | 2,048 | Token batch size for prompt processing |

---

## Permissions

| Permission | Why it is needed |
|---|---|
| `INTERNET` | Firebase Analytics, Firestore (feedback reports), Play Asset Delivery |
| `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE` | Checks connectivity before Asset Delivery download |
| `WAKE_LOCK` | Prevents the device from sleeping during long inference runs |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Keeps background model loading alive |

---

## Firebase Integration

- **Firebase Analytics** — anonymous usage telemetry (no personal data or message content)
- **Firebase Firestore** — stores content reports submitted via the Report Content menu
- Requires `app/google-services.json` (see Building → Step 4)
- The Advertising ID permission is explicitly removed from the manifest

---

## Privacy

All conversation data is stored **only in the on-device Room (SQLite) database** under the app's private storage directory. No message content is ever transmitted to any server. The only outbound network activity is:

1. Anonymous Firebase Analytics events (no message text)
2. When a user explicitly submits a content report — the flagged message text is sent to Firestore

---

## Releases

| Version | versionCode | Date | Notes |
|---|---|---|---|
| **v1.0.4** | 10009 | March 2025 | Initial public release. Matches Google Play. Fine-tuned Llama 3.2 2B Q8 on Indian Banking / RBI regulatory data. CPU-only inference via llama.cpp JNI. Multi-conversation history, streaming output, configurable inference parameters. |

---

## License

| Component | License |
|---|---|
| App source code (this repo) | [MIT License](LICENSE) — Copyright (c) 2025 ReguChat AI |
| [llama.cpp](https://github.com/ggerganov/llama.cpp) | MIT License — Copyright (c) 2023 Georgi Gerganov |
| Llama 3.2 base model weights | [Llama 3.2 Community License](https://www.llama.com/llama3_2/license/) — Meta Platforms, Inc. |
| Jetpack Compose / Room / DataStore / Navigation | Apache 2.0 |

> **Important:** The fine-tuned model weights (`final_model_q8.gguf`) are derived from Llama 3.2 and are subject to the [Llama 3.2 Community License Agreement](https://www.llama.com/llama3_2/license/). The model is provided for **research purposes only** and may not be used commercially without a separate licence from Meta Platforms, Inc. The MIT licence covers the application source code only — it does not extend to the model weights.
