package com.reguchatai.llamaandroid.llm

import android.content.Context
import android.util.Log
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.llm.model.ModelProvider
import com.reguchatai.llamaandroid.llm.model.ModelState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import com.google.android.play.core.assetpacks.AssetPackManager
import com.google.android.play.core.assetpacks.AssetPackManagerFactory
import com.google.android.play.core.assetpacks.model.AssetPackStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.withTimeout

import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope




class ProdModelProvider(private val context: Context) : ModelProvider {
    private var modelPath: String? = null

    override fun getModelPath(): String {
        return modelPath ?: run {
            // First check local files directory
            val localModel = File(context.filesDir, ModelConfig.MODEL_NAME)
            if (localModel.exists() && localModel.length() == ModelConfig.MODEL_SIZE) {
                modelPath = localModel.absolutePath
                return localModel.absolutePath
            }

            // Then check asset pack location if in install-time mode
            val assetPackManager = AssetPackManagerFactory.getInstance(context)
            val packLocation = assetPackManager.getPackLocation("modelpack")
            if (packLocation != null) {
                val modelFile = File(packLocation.assetsPath(), ModelConfig.MODEL_NAME)
                if (modelFile.exists() && modelFile.length() == ModelConfig.MODEL_SIZE) {
                    modelPath = modelFile.absolutePath
                    return modelFile.absolutePath
                }
            }

            // If nothing found, throw error
            throw IllegalStateException("Model not ready - Check asset installation")
        }
    }

    override suspend fun getModel(): Flow<ModelState> = flow {
        // Access SharedPreferences to check if the model was previously downloaded.
        val sharedPref = context.getSharedPreferences("model_prefs", Context.MODE_PRIVATE)
        val localModel = File(context.filesDir, ModelConfig.MODEL_NAME)

        // If flag is set and the file exists with sufficient size, emit Ready immediately.
        if (sharedPref.getBoolean("model_downloaded", false) &&
            localModel.exists() && localModel.length() >= ModelConfig.MIN_MODEL_SIZE) {
            modelPath = localModel.absolutePath
            emit(ModelState.Ready(modelPath!!))
            return@flow
        }

        // Otherwise, start with NotInstalled state.
        emit(ModelState.NotInstalled)

        // Check if local model file already exists and is complete.
        if (localModel.exists() && localModel.length() >= ModelConfig.MIN_MODEL_SIZE) {
            modelPath = localModel.absolutePath
            sharedPref.edit().putBoolean("model_downloaded", true).apply()
            emit(ModelState.Ready(modelPath!!))
            return@flow
        }

        // Try the asset pack method first.
        val assetPackManager = AssetPackManagerFactory.getInstance(context)
        val packLocation = assetPackManager.getPackLocation("modelpack")
        if (packLocation != null && !packLocation.assetsPath().isNullOrEmpty()) {
            val assetModelFile = File(packLocation.assetsPath(), ModelConfig.MODEL_NAME)
            if (!assetModelFile.exists() || assetModelFile.length() < ModelConfig.MIN_MODEL_SIZE) {
                Log.d(TAG, "Attempting to fetch asset pack 'modelpack'")
                try {
                    withTimeout(60000L) {
                        suspendCancellableCoroutine<Unit> { cont ->
                            val request = assetPackManager.fetch(listOf("modelpack"))
                            val progressListener = { state: com.google.android.play.core.assetpacks.AssetPackState ->
                                if (state.status() == AssetPackStatus.DOWNLOADING) {
                                    val progress = ModelState.Downloading(
                                        bytesDownloaded = state.bytesDownloaded(),
                                        totalBytes = state.totalBytesToDownload(),
                                        progress = state.bytesDownloaded().toFloat() / state.totalBytesToDownload()
                                    )
                                    CoroutineScope(Dispatchers.Main).launch {
                                        emit(progress)
                                    }
                                }
                            }
                            request.addOnSuccessListener { cont.resume(Unit) }
                                .addOnFailureListener { cont.resumeWithException(it) }
                            assetPackManager.registerListener(progressListener)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Asset pack fetch failed", e)
                }
            }
            if (assetModelFile.exists() && assetModelFile.length() >= ModelConfig.MIN_MODEL_SIZE) {
                modelPath = assetModelFile.absolutePath
                sharedPref.edit().putBoolean("model_downloaded", true).apply()
                emit(ModelState.Ready(modelPath!!))
                return@flow
            }
        }

        // Fallback: Copy from assets.
        try {
            withContext(Dispatchers.IO) {
                context.assets.open(ModelConfig.MODEL_NAME).use { input ->
                    val totalBytes = input.available().toLong()
                    var bytesRead = 0L
                    val buffer = ByteArray(8192)

                    localModel.parentFile?.mkdirs()

                    FileOutputStream(localModel).use { output ->
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            bytesRead += read
                            emit(
                                ModelState.Downloading(
                                    bytesDownloaded = bytesRead,
                                    totalBytes = totalBytes,
                                    progress = bytesRead.toFloat() / totalBytes
                                )
                            )
                        }
                    }
                    if (localModel.exists() && localModel.length() >= ModelConfig.MIN_MODEL_SIZE) {
                        modelPath = localModel.absolutePath
                    }
                }
            }
            if (modelPath != null) {
                sharedPref.edit().putBoolean("model_downloaded", true).apply()
                emit(ModelState.Ready(modelPath!!))
                return@flow
            } else {
                emit(ModelState.Error("Model copy from assets failed"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error copying model from assets", e)
            emit(ModelState.Error(e.message ?: "Unknown error"))
        }
    }




    override suspend fun ensureModelAvailable(): Boolean {
        return try {
            val localModel = File(context.filesDir, ModelConfig.MODEL_NAME)
            if (localModel.exists() && localModel.length() == ModelConfig.MODEL_SIZE) {
                modelPath = localModel.absolutePath
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error ensuring model availability", e)
            false
        }
    }

    override fun cleanup() {
        try {
            val localModel = File(context.filesDir, ModelConfig.MODEL_NAME)
            if (localModel.exists()) {
                localModel.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up", e)
        }
    }

    companion object {
        private const val TAG = "ProdModelProvider"
    }
 
    private suspend fun fetchAssetPack(assetPackManager: AssetPackManager, assetPackName: String) {
        suspendCancellableCoroutine<Unit> { cont ->
            assetPackManager.fetch(listOf(assetPackName))
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
    }
}