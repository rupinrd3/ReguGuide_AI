package com.reguchatai.llamaandroid.model

import kotlinx.coroutines.flow.Flow

object ModelConstants {
    const val MODEL_NAME = "llama-3.2-1b-instruct.gguf"
    const val MODEL_VERSION = "1.0"
    const val MODEL_SIZE = 1_288_490_188L  // 1.2GB in bytes
    const val MIN_FREE_SPACE = 2_147_483_648L  // 2GB required
    const val MIN_MEMORY = 1_073_741_824L  // 1GB minimum RAM
    const val BUFFER_SIZE = 8192
}

data class ModelInfo(
    val name: String = ModelConstants.MODEL_NAME,
    val version: String = ModelConstants.MODEL_VERSION,
    val size: Long = ModelConstants.MODEL_SIZE,
    val hash: String,
    val url: String,
    val minMemoryRequired: Long = ModelConstants.MIN_MEMORY,
    val minStorageRequired: Long = ModelConstants.MIN_FREE_SPACE
)

data class SystemRequirements(
    val hasEnoughStorage: Boolean,
    val hasEnoughMemory: Boolean,
    val availableStorage: Long,
    val availableMemory: Long
)

data class DownloadProgress(
    val bytesDownloaded: Long = 0,
    val totalBytes: Long = 0,
    val progress: Float = 0f
)

interface ModelManager {
    suspend fun ensureModelAvailable(): Flow<ModelResult>
    suspend fun getModelPath(): String?
    suspend fun clearModel()
    fun isModelAvailable(): Boolean
    fun checkSystemRequirements(): SystemRequirements
}