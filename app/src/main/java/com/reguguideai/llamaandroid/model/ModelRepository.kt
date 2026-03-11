package com.reguchatai.llamaandroid.model

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class ModelRepository(
    private val modelManager: ModelManager,
    private val modelPreferences: ModelPreferences
) {
    suspend fun ensureModelAvailable(): Flow<ModelResult> = flow {
        try {
            // Check system requirements first
            val requirements = modelManager.checkSystemRequirements()
            if (!requirements.hasEnoughStorage || !requirements.hasEnoughMemory) {
                val error = buildErrorMessage(requirements)
                Log.e(TAG, error)
                emit(ModelResult.Error(error))
                return@flow
            }

            // Check if we have a cached path
            val cachedPath = modelPreferences.modelPath.first()
            if (cachedPath != null && modelManager.isModelAvailable()) {
                emit(ModelResult.Success(cachedPath))
                return@flow
            }

            // Download or verify model
            modelManager.ensureModelAvailable().collect { result ->
                when (result) {
                    is ModelResult.Success -> {
                        modelPreferences.setModelPath(result.modelPath)
                        emit(result)
                    }
                    is ModelResult.Progress -> {
                        emit(result)
                    }
                    is ModelResult.Error -> {
                        Log.e(TAG, "Model availability error: ${result.message}")
                        emit(result)
                    }

                    is ModelResult.Loading -> TODO()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in ensureModelAvailable", e)
            emit(ModelResult.Error("Failed to ensure model availability: ${e.message}"))
        }
    }

    suspend fun getModelPath(): String? {
        return try {
            modelManager.getModelPath()?.also { path ->
                modelPreferences.setModelPath(path)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting model path", e)
            null
        }
    }

    suspend fun clearModel() {
        try {
            modelManager.clearModel()
            modelPreferences.clearModelPath()
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing model", e)
        }
    }

    suspend fun getModelStatus(): Flow<ModelStatus> = modelPreferences.modelPath.map { path ->
        when {
            path == null -> ModelStatus.NotDownloaded
            !modelManager.isModelAvailable() -> ModelStatus.NeedsRedownload
            else -> ModelStatus.Ready(path)
        }
    }

    private fun buildErrorMessage(requirements: SystemRequirements): String {
        return when {
            !requirements.hasEnoughStorage -> {
                "Insufficient storage space. " +
                "Required: ${ModelConstants.MIN_FREE_SPACE / 1024 / 1024}MB, " +
                "Available: ${requirements.availableStorage / 1024 / 1024}MB"
            }
            !requirements.hasEnoughMemory -> {
                "Insufficient memory. " +
                "Required: ${ModelConstants.MIN_MEMORY / 1024 / 1024}MB, " +
                "Available: ${requirements.availableMemory / 1024 / 1024}MB"
            }
            else -> "Unknown system requirements error"
        }
    }

    companion object {
        private const val TAG = "ModelRepository"
    }
}

sealed class ModelStatus {
    object NotDownloaded : ModelStatus()
    object NeedsRedownload : ModelStatus()
    data class Ready(val path: String) : ModelStatus()
}