package com.reguchatai.llamaandroid.llm.model

import android.content.Context
import android.util.Log
import com.reguchatai.llamaandroid.error.AppError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File

class ModelInitializer(private val context: Context) {
    suspend fun initializeModel(): Flow<ModelState> = flow {
        try {
            emit(ModelState.NotInstalled)

            val modelFile = File(context.filesDir, MODEL_FILENAME)
            if (!modelFile.exists() || modelFile.length() != MODEL_SIZE) {
                emit(ModelState.Downloading(0, MODEL_SIZE, 0f))
                copyModelFromAssets(modelFile) { progress ->
                    emit(progress)
                }
            }

            emit(ModelState.Ready(modelFile.absolutePath))
        } catch (e: Exception) {
            Log.e(TAG, "Model initialization failed", e)
            emit(ModelState.Error(e.message ?: "Unknown error"))
            throw AppError.ModelError("Failed to initialize model", e)
        }
    }

    private suspend fun copyModelFromAssets(
        outputFile: File,
        progressCallback: suspend (ModelState.Downloading) -> Unit
    ) {
        try {
            context.assets.open(MODEL_FILENAME).use { input ->
                val buffer = ByteArray(BUFFER_SIZE)
                var bytesRead: Int
                var totalBytesRead = 0L

                outputFile.outputStream().use { output ->
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalBytesRead += bytesRead
                        
                        val progress = totalBytesRead.toFloat() / MODEL_SIZE
                        progressCallback(
                            ModelState.Downloading(
                                bytesDownloaded = totalBytesRead,
                                totalBytes = MODEL_SIZE,
                                progress = progress
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            outputFile.delete()
            throw e
        }
    }

    companion object {
        private const val TAG = "ModelInitializer"
        private const val MODEL_FILENAME = "final_model_q8.gguf"
        private const val MODEL_SIZE = 1_288_490_188L // 1.2GB
        private const val BUFFER_SIZE = 8192
    }
}