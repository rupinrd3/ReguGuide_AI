package com.reguchatai.llamaandroid.model

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class ModelManagerImpl(
    private val context: Context,
    private val modelInfo: ModelInfo
) : ModelManager {
    
    private val modelFile: File by lazy {
        File(context.filesDir, "models/${modelInfo.name}_${modelInfo.version}.gguf")
    }

    override fun checkSystemRequirements(): SystemRequirements {
        val stat = StatFs(context.filesDir.path)
        val availableStorage = stat.availableBlocksLong * stat.blockSizeLong
        
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        
        return SystemRequirements(
            hasEnoughStorage = availableStorage >= modelInfo.minStorageRequired,
            hasEnoughMemory = memoryInfo.availMem >= modelInfo.minMemoryRequired,
            availableStorage = availableStorage,
            availableMemory = memoryInfo.availMem
        )
    }

    override suspend fun ensureModelAvailable(): Flow<ModelResult> = flow {
        val requirements = checkSystemRequirements()
        if (!requirements.hasEnoughStorage) {
            emit(ModelResult.Error(
                "Insufficient storage space. Need ${modelInfo.minStorageRequired/1024/1024}MB, " +
                "have ${requirements.availableStorage/1024/1024}MB"
            ))
            return@flow
        }
        if (!requirements.hasEnoughMemory) {
            emit(ModelResult.Error(
                "Insufficient memory. Need ${modelInfo.minMemoryRequired/1024/1024}MB, " +
                "have ${requirements.availableMemory/1024/1024}MB"
            ))
            return@flow
        }

        if (isModelAvailable() && verifyHash()) {
            emit(ModelResult.Success(modelFile.absolutePath))
            return@flow
        }

        try {
            downloadModel().collect { progress ->
                emit(progress)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error ensuring model availability", e)
            emit(ModelResult.Error(e.message ?: "Unknown error"))
        }
    }

    override suspend fun getModelPath(): String? {
        return if (isModelAvailable() && verifyHash()) {
            modelFile.absolutePath
        } else {
            null
        }
    }

    override fun isModelAvailable(): Boolean {
        return modelFile.exists() && modelFile.length() == modelInfo.size
    }

    override suspend fun clearModel() {
        withContext(Dispatchers.IO) {
            if (modelFile.exists()) {
                modelFile.delete()
            }
        }
    }

    private suspend fun downloadModel(): Flow<ModelResult> = flow {
        modelFile.parentFile?.mkdirs()
        
        val url = URL(modelInfo.url)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 30000
            readTimeout = 300000
            instanceFollowRedirects = true
        }

        try {
            val contentLength = connection.contentLength.toLong()
            var bytesDownloaded = 0L
            val buffer = ByteArray(ModelConstants.BUFFER_SIZE)

            connection.inputStream.use { input ->
                FileOutputStream(modelFile).use { output ->
                    var bytes = input.read(buffer)
                    while (bytes >= 0) {
                        output.write(buffer, 0, bytes)
                        bytesDownloaded += bytes
                        val progress = bytesDownloaded.toFloat() / contentLength
                        
                        emit(ModelResult.Progress(
                            bytesDownloaded = bytesDownloaded,
                            totalBytes = contentLength,
                            progress = progress
                        ))
                        
                        bytes = input.read(buffer)
                    }
                }
            }

            if (verifyHash()) {
                emit(ModelResult.Success(modelFile.absolutePath))
            } else {
                modelFile.delete()
                emit(ModelResult.Error("Hash verification failed"))
            }
        } catch (e: Exception) {
            modelFile.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun verifyHash(): Boolean = withContext(Dispatchers.IO) {
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            modelFile.inputStream().use { input ->
                val buffer = ByteArray(ModelConstants.BUFFER_SIZE)
                var bytes = input.read(buffer)
                while (bytes >= 0) {
                    digest.update(buffer, 0, bytes)
                    bytes = input.read(buffer)
                }
            }
            
            val calculatedHash = digest.digest().joinToString("") { 
                "%02x".format(it) 
            }
            
            calculatedHash == modelInfo.hash
        } catch (e: Exception) {
            Log.e(TAG, "Error verifying hash", e)
            false
        }
    }

    companion object {
        private const val TAG = "ModelManagerImpl"
    }
}