package com.reguchatai.llamaandroid.config

object ModelConfig {
    const val ENABLE_TEXT_SELECTION = "yes"  // Set to "no" to disable text copying
    fun isTextSelectionEnabled() = ENABLE_TEXT_SELECTION.equals("yes", ignoreCase = true)
    // Model identification
    const val MODEL_NAME = "final_model_q8.gguf"
    const val MODEL_SIZE = 1_288_490_188L  // 1.2GB in bytes
    const val MIN_MODEL_SIZE = 1_200_000_000L
    
    // Context and token settings
    const val CONTEXT_SIZE = 16000
    const val MAX_RESPONSE_TOKENS = 2048
    const val MIN_RESPONSE_TOKENS = 256
    
    // Memory management for 6GB limit
    const val MAX_MEMORY_USAGE = 6_442_450_944L     // 6GB in bytes
    const val MIN_FREE_MEMORY = 536_870_912L        // 512MB in bytes
    const val SAFE_MEMORY_THRESHOLD = 1_073_741_824L // 1GB safety buffer
    
    // Thread and batch settings
    const val NUM_THREADS = 6
    const val NUM_BATCH_THREADS = 6
    const val BATCH_SIZE = 2048
    
    // Error handling and retry settings
    const val MAX_RETRY_ATTEMPTS = 3
    const val RETRY_DELAY_MS = 1000L
    const val ERROR_THRESHOLD = 5
    
    // Development settings
    const val DEV_MODE = true
    const val DEV_MODEL_ASSET_PATH = "modelpack/src/main/assets/final_model_q8.gguf"
    
    // Resource monitoring thresholds
    const val CPU_USAGE_THRESHOLD = 90  // percentage
    const val BATTERY_LOW_THRESHOLD = 15 // percentage
    
    // Model performance settings
    const val DEFAULT_TEMPERATURE = 0.3f
    const val DEFAULT_TOP_P = 0.90f
    const val MAX_GENERATION_SECONDS = 180
    const val SHOW_TOKEN_GENERATION_SPEED = true  // Set to false to disable token speed display
}