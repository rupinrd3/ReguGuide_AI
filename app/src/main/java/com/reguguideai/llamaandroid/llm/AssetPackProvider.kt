package com.reguchatai.llamaandroid.llm

import android.content.Context
import android.util.Log
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.llm.model.ModelProvider
import com.reguchatai.llamaandroid.llm.model.ModelState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File
import java.io.FileOutputStream

class AssetPackProvider(
    private val context: Context
) : ModelProvider {
    private val modelFile: File = File(context.filesDir, ModelConfig.MODEL_NAME)
    init {
        Log.d(TAG, "AssetPackProvider initialized. Model path: ${modelFile.absolutePath}")
    }
    override fun getModelPath(): String = modelFile.absolutePath

    override suspend fun getModel(): Flow<ModelState> = flow {
        // Get the SharedPreferences instance.
        val sharedPref = context.getSharedPreferences("model_prefs", Context.MODE_PRIVATE)
        
        // Check if the "model_downloaded" flag is set and the file exists with sufficient size.
        if (sharedPref.getBoolean("model_downloaded", false) &&
            modelFile.exists() && modelFile.length() >= ModelConfig.MIN_MODEL_SIZE) {
            Log.d(TAG, "Model already downloaded; emitting Ready state.")
            emit(ModelState.Ready(modelFile.absolutePath))
            return@flow
        }

        Log.d(TAG, "Checking assets directory: ${context.assets.list("")?.joinToString()}")
        emit(ModelState.NotInstalled)

        try {
            // Log found assets for debugging.
            context.assets.list("")?.forEach {
                Log.d(TAG, "Found asset: $it")
            }
            
            // Proceed to copy the model file from assets.
            copyModelFromAssets().collect { state ->
                emit(state)
                // If the model copy succeeded, mark it as downloaded.
                if (state is ModelState.Ready) {
                    sharedPref.edit().putBoolean("model_downloaded", true).apply()
                    Log.d(TAG, "Model copy complete; flag stored in SharedPreferences.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error accessing assets", e)
            emit(ModelState.Error(e.message ?: "Unknown error"))
        }
    }


    private suspend fun copyModelFromAssets(): Flow<ModelState> = flow {
        try {
            Log.d(TAG, "Starting model copy from assets")
            modelFile.parentFile?.mkdirs()
            
            // Explicit verification
            if (!context.assets.list("")?.contains(ModelConfig.MODEL_NAME)!!) {
                throw Exception("Model not found in assets")
            }
            
            context.assets.open(ModelConfig.MODEL_NAME).use { input ->
                val buffer = ByteArray(BUFFER_SIZE)
                var totalBytes = 0L
                val assetFileSize = input.available().toLong()
                
                FileOutputStream(modelFile).use { output ->
                    var bytes = input.read(buffer)
                    while (bytes >= 0) {
                        output.write(buffer, 0, bytes)
                        totalBytes += bytes
                        emit(ModelState.Downloading(totalBytes, assetFileSize, totalBytes.toFloat() / assetFileSize))
                        bytes = input.read(buffer)
                    }
                }
            }
            
            if (modelFile.exists()) {
                emit(ModelState.Ready(modelFile.absolutePath))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Asset copy failed", e)
            emit(ModelState.Error(e.message ?: "Unknown error"))
        }
    }



    override suspend fun ensureModelAvailable(): Boolean {
        return try {
            var success = false
            getModel().collect { state ->
                success = state is ModelState.Ready
            }
            success
        } catch (e: Exception) {
            Log.e(TAG, "Error ensuring model availability", e)
            false
        }
    }

    override fun cleanup() {
        try {
            if (modelFile.exists()) {
                modelFile.delete()
                Log.d(TAG, "Model file deleted during cleanup")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up model file", e)
        }
    }

    companion object {
        private const val TAG = "AssetPackProvider"
        private const val BUFFER_SIZE = 8192
    }
}