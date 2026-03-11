package com.reguchatai.llamaandroid.llm

import android.util.Log
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.data.db.entity.Message
import com.reguchatai.llamaandroid.error.AppError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import android.content.Context
import com.reguchatai.llamaandroid.llm.model.ModelProvider
import java.io.FileOutputStream
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalCoroutinesApi::class)
class LlamaManager(
    private val context: Context,
    private val modelProvider: ModelProvider
) {
    private val messageQueue = Channel<GenerationRequest>(Channel.BUFFERED)
    private val isInitialized = AtomicBoolean(false)
    private val isGenerating = AtomicBoolean(false)
    private val shouldStop = AtomicBoolean(false)
    private val activeConversationId = AtomicReference<String?>(null)
    // private var currentChatContext: String? = null
    // private var currentChatId: String? = null

    companion object {
        private const val TAG = "LlamaManager"

        init {
            try {
                System.loadLibrary("omp")
                System.loadLibrary("llama-jni")
                Log.d(TAG, "Successfully loaded llama-jni library")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load llama-jni library", e)
                throw AppError.ModelError("Failed to load native library", e)
            }
        }
    }

    private data class GenerationRequest(
        val chatId: String,  // Add this
        val messages: List<Message>,
        val temperature: Float,
        val topP: Float,
        val maxTokens: Int,
        val callback: LlamaCallback,
        val systemRole: String
    )


    private external fun nativeInitialize(modelPath: String): Boolean
    private external fun nativeGenerate(
        prompt: String,
        temperature: Float,
        topP: Float,
        maxTokens: Int,
        callback: LlamaCallback,
        useDynamicTopK: Boolean = true
    )

    private external fun nativeCleanup()
    private external fun nativeStopGeneration()

    private fun getModelPath(): String {
        return try {
            modelProvider.getModelPath()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting model path from provider", e)
            throw AppError.ModelError("Failed to get model path", e)
        }
    }

    suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (isInitialized.get()) {
                Log.d(TAG, "Model already initialized, skipping initialization")
                return@withContext true
            }

            // Get the model path from the provider
            val providerPath = getModelPath()
            val fullPath = if (providerPath.startsWith("/")) {
                providerPath
            } else {
                "${context.filesDir.absolutePath}/$providerPath"
            }
            Log.d(TAG, "Starting model initialization from path: $fullPath")

            val modelFile = File(fullPath)

            // If the model file does not exist, attempt to copy it from assets (fallback)
            if (!modelFile.exists()) {
                Log.e(TAG, "Model file not found at $fullPath. Attempting to copy from assets.")
                try {
                    context.assets.open(ModelConfig.MODEL_NAME).use { input ->
                        FileOutputStream(modelFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    Log.d(TAG, "Model file copied from assets to $fullPath")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to copy model file from assets", e)
                    return@withContext false
                }
            }

            // Wait until the model file is fully available (i.e. file size equals expected size)
            if (modelFile.length() < ModelConfig.MODEL_SIZE) {
                Log.d(TAG, "Model file incomplete. Current size: ${modelFile.length()}, expected: ${ModelConfig.MODEL_SIZE}. Waiting for file to be ready.")
                val timeout = 90000L  // Maximum wait time (60 seconds)
                val interval = 1000L  // Check every 1 second
                var waited = 0L
                while (waited < timeout && modelFile.length() != ModelConfig.MODEL_SIZE) {
                    delay(interval)
                    waited += interval
                    Log.d(TAG, "Waiting... model file size: ${modelFile.length()}")
                }
                if (modelFile.length() < ModelConfig.MODEL_SIZE) {
                    Log.e(TAG, "Model file still incomplete after waiting: ${modelFile.length()} bytes")
                    return@withContext false
                }
            }

            // Cleanup previous instance if necessary
            if (isInitialized.get()) {
                Log.d(TAG, "Model already initialized, cleaning up first")
                cleanup()
            }

            try {
                // Initialize the native model using the complete model file
                val success = nativeInitialize(fullPath)
                if (!success) {
                    Log.e(TAG, "Native model initialization failed")
                    return@withContext false
                }

                isInitialized.set(true)
                Log.d(TAG, "Model initialized successfully")
                return@withContext true
            } catch (e: UnsatisfiedLinkError) {
                Log.e(TAG, "CPU compatibility issue detected", e)
                isInitialized.set(false)
                return@withContext false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize model", e)
            isInitialized.set(false)
            return@withContext false
        } finally {
            if (!isInitialized.get()) {
                try {
                    cleanup()
                } catch (e: Exception) {
                    Log.e(TAG, "Error during cleanup after failed initialization", e)
                }
            }
        }
    }

    suspend fun startConversation(chatId: String) = withContext(Dispatchers.IO) {
        if (activeConversationId.get() == null) {
            Log.d(TAG, "Starting conversation: setting context to $chatId")
            if (!initialize()) {
                throw AppError.ModelError("Failed to initialize model for conversation $chatId")
            }
            activeConversationId.set(chatId)
        } else if (activeConversationId.get() != chatId) {
            Log.d(TAG, "Switching conversation from ${activeConversationId.get()} to $chatId")
            cleanup()  // Clear current state
            if (!initialize()) {
                throw AppError.ModelError("Failed to reinitialize model for conversation $chatId")
            }
            activeConversationId.set(chatId)
        } else {
            Log.d(TAG, "Continuing conversation context for $chatId")
        }
    }

    suspend fun generate(
        chatId: String,
        messages: List<Message>,
        temperature: Float,
        topP: Float,
        maxTokens: Int,
        callback: LlamaCallback,
        systemRole: String,
        useDynamicTopK: Boolean = true 
    ) = withContext(Dispatchers.IO) {
        if (!isInitialized.get()) {
            throw AppError.ModelError("Model not initialized")
        }
        if (activeConversationId.get() != chatId) {
            throw AppError.ModelError("Conversation context mismatch; please call startConversation() first")
        }
        // Build the prompt using the conversation history.
        val prompt = buildConversationPrompt(messages, systemRole)
        Log.d(TAG, "Prompt: [$prompt]")
        nativeGenerate(
            prompt,
            temperature.coerceIn(0f, 1f),
            topP.coerceIn(0f, 1f),
            maxTokens,
            callback,
            useDynamicTopK 
        )
    }



    private suspend fun processGeneration(
        chatId: String,
        messages: List<Message>,
        temperature: Float,
        topP: Float,
        maxTokens: Int,
        callback: LlamaCallback,
        systemRole: String
    ) {
        // Ensure that the active model context matches the chat for which we want to generate a response.
        ensureConversationContext(chatId)

        shouldStop.set(false)
        val prompt = buildConversationPrompt(messages, systemRole)
        val wrappedCallback = object : LlamaCallback {
            override fun onToken(token: String) {
                if (shouldStop.get()) {
                    throw AppError.ModelError("Generation stopped by user")
                }
                callback.onToken(token)
            }
            override fun onError(error: Throwable) {
                callback.onError(error)
            }
            override fun onComplete() {
                callback.onComplete()
            }
        }
        nativeGenerate(
            prompt,
            temperature.coerceIn(0f, 1f),
            topP.coerceIn(0f, 1f),
            maxTokens,
            wrappedCallback
        )
    }

    private suspend fun ensureConversationContext(chatId: String) {
        // If the model's active conversation differs from the incoming chat id,
        // we need to reinitialize the model (to avoid context leakage).
        if (activeConversationId.get() != chatId) {
            Log.d(TAG, "Switching conversation context from ${activeConversationId.get()} to $chatId")
            cleanup()  // Reset model state, token history, etc.
            if (!initialize()) {
                throw AppError.ModelError("Failed to reinitialize model for conversation $chatId")
            }
            activeConversationId.set(chatId)
        }
    }


    private fun buildConversationPrompt(
        messages: List<Message>,
        systemRole: String
    ): String = buildString {
        appendLine(systemRole)
        appendLine()
        
        messages.takeLast(10).forEach { message ->
            if (message.isUserMessage) {
                appendLine("Human: ${message.content}")
            } else {
                appendLine("Assistant: ${message.content}")
            }
            appendLine()
        }
        
        // Append "Assistant:" with a trailing space so the model knows to generate text.
        append("Assistant: ")
    }



    suspend fun cleanup() = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting cleanup")
            if (isGenerating.get()) {
                stopGeneration()
            }
            nativeCleanup()
            isInitialized.set(false)
            isGenerating.set(false)
            Log.d(TAG, "Cleanup completed successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error during cleanup", e)
            throw AppError.ModelError("Cleanup failed", e)
        }
    }

    fun stopGeneration() {
        shouldStop.set(true)
        nativeStopGeneration()
        isGenerating.set(false)
        activeConversationId.set(null)
    }


    fun isInitialized(): Boolean = isInitialized.get()

    fun onAppPause() {
        if (isGenerating.get()) {
            stopGeneration()
        }
    }

    fun onAppResume() {
        shouldStop.set(false)
    }
}
