package com.reguchatai.llamaandroid.llm.model

import kotlinx.coroutines.flow.Flow

sealed class ModelState {
    object NotInstalled : ModelState()
    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progress: Float
    ) : ModelState()
    data class Error(val message: String) : ModelState()
    data class Ready(val path: String) : ModelState()
}

interface ModelProvider {
    suspend fun getModel(): Flow<ModelState>
    fun getModelPath(): String
    suspend fun ensureModelAvailable(): Boolean
    fun cleanup()
}

enum class BuildType {
    DEBUG,
    RELEASE
}