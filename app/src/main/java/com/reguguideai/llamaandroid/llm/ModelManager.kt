package com.reguchatai.llamaandroid.llm

import android.content.Context
import android.util.Log
import com.reguchatai.llamaandroid.config.ModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import com.reguchatai.llamaandroid.llm.model.ModelState
import com.reguchatai.llamaandroid.error.AppError
import com.reguchatai.llamaandroid.llm.model.BuildType

class ModelManager(private val context: Context) {
    private var currentModelPath: String? = null
    private var isModelReady = false

    fun getModelPath(): String {
        return currentModelPath ?: File(context.filesDir, ModelConfig.MODEL_NAME).absolutePath
    }

    fun isModelReady(): Boolean = isModelReady

    suspend fun ensureModelExists(): Flow<ModelState> = flow {
        val modelFile = File(context.filesDir, ModelConfig.MODEL_NAME)

        try {
            // Check if model exists and is correct size
            if (modelFile.exists() && modelFile.length() == ModelConfig.MODEL_SIZE) {
                currentModelPath = modelFile.absolutePath
                isModelReady = true
                emit(ModelState.Ready(modelFile.absolutePath))
                return@flow
            }

            // Copy from assets in development mode
            if (ModelConfig.DEV_MODE) {
                copyFromAssets(modelFile)
                return@flow
            }

            // If we get here, something went wrong
            emit(ModelState.Error("Model not found or invalid"))
            
        } catch (e: Exception) {
            Log.e(TAG, "Error ensuring model exists", e)
            modelFile.delete()
            emit(ModelState.Error(e.message ?: "Unknown error"))
            throw AppError.ModelError("Failed to ensure model exists", e)
        }
    }

    private suspend fun copyFromAssets(modelFile: File) {
        withContext(Dispatchers.IO) {
            try {
                context.assets.open(ModelConfig.DEV_MODEL_ASSET_PATH).use { input ->
                    val totalBytes = input.available().toLong()
                    var bytesDownloaded = 0L
                    val buffer = ByteArray(BUFFER_SIZE)

                    FileOutputStream(modelFile).use { output ->
                        var bytes = input.read(buffer)
                        while (bytes >= 0) {
                            output.write(buffer, 0, bytes)
                            bytesDownloaded += bytes
                            bytes = input.read(buffer)
                        }
                    }
                }

                // Verify file size
                if (modelFile.length() != ModelConfig.MODEL_SIZE) {
                    throw AppError.ModelError("Model file size mismatch")
                }

                currentModelPath = modelFile.absolutePath
                isModelReady = true

            } catch (e: Exception) {
                Log.e(TAG, "Error copying model from assets", e)
                modelFile.delete()
                throw AppError.ModelError("Failed to copy model from assets", e)
            }
        }
    }

    suspend fun cleanup() {
        try {
            withContext(Dispatchers.IO) {
                val provider = ModelProviderFactory(context).createProvider(
                    if (ModelConfig.DEV_MODE) BuildType.DEBUG else BuildType.RELEASE
                )
                provider.cleanup()
            }
        } catch (e: Exception) {
            throw AppError.ModelError("Failed to cleanup model", e)
        }
    }

    companion object {
        private const val TAG = "ModelManager"
        private const val BUFFER_SIZE = 8192
    }
}

