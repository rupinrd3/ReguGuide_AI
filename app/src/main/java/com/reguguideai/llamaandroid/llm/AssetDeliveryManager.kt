package com.reguchatai.llamaandroid.llm

import android.content.Context
import android.util.Log
import com.google.android.play.core.assetpacks.AssetPackManagerFactory
import com.google.android.play.core.assetpacks.model.AssetPackStatus
import com.reguchatai.llamaandroid.llm.model.ModelState
import com.google.android.play.core.assetpacks.AssetPackStates  // <-- Added import
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AssetDeliveryManager(private val context: Context) {
    private val assetPackManager = AssetPackManagerFactory.getInstance(context)
    private val modelPackName = "modelpack"

    suspend fun getModel(): Flow<ModelState> = flow {
        try {
            val assetPackStates = suspendCancellableCoroutine<AssetPackStates> { continuation ->
                assetPackManager.getPackStates(listOf(modelPackName))
                    .addOnSuccessListener { states ->
                        continuation.resume(states)
                    }
                    .addOnFailureListener { exception ->
                        continuation.resumeWithException(exception)
                    }
                continuation.invokeOnCancellation {
                    Log.e("AssetDeliveryManager", "Coroutine cancelled while fetching asset pack states")
                }
            }


            val assetPackState = assetPackStates.packStates()[modelPackName]
            if (assetPackState == null) {
                emit(ModelState.Error("Model pack state not found"))
                return@flow
            }

            when (assetPackState.status()) {
                AssetPackStatus.PENDING -> emit(ModelState.NotInstalled)
                AssetPackStatus.DOWNLOADING -> {
                    val progress = assetPackState.bytesDownloaded().toFloat() / assetPackState.totalBytesToDownload()
                    emit(
                        ModelState.Downloading(
                            bytesDownloaded = assetPackState.bytesDownloaded(),
                            totalBytes = assetPackState.totalBytesToDownload(),
                            progress = progress
                        )
                    )
                }
                AssetPackStatus.COMPLETED -> {
                    val location = assetPackManager.getPackLocation(modelPackName)?.assetsPath()
                    if (location != null) {
                        emit(ModelState.Ready(location))
                    } else {
                        emit(ModelState.Error("Asset pack location not found"))
                    }
                }
                AssetPackStatus.FAILED -> emit(ModelState.Error("Download failed"))
                else -> emit(ModelState.Error("Unknown state"))
            }

            suspendCancellableCoroutine<Unit> { continuation ->
                assetPackManager.fetch(listOf(modelPackName))
                    .addOnSuccessListener { continuation.resume(Unit) }
                    .addOnFailureListener { continuation.resumeWithException(it) }
                continuation.invokeOnCancellation {
                    Log.e("AssetDeliveryManager", "Coroutine cancelled while fetching model pack")
                }
            }

        } catch (e: Exception) {
            emit(ModelState.Error(e.message ?: "Unknown error"))
        }
    }

    fun getAssetPath(): String? {
        return try {
            val packLocation = assetPackManager.getPackLocation(modelPackName)
            packLocation?.assetsPath()
        } catch (e: Exception) {
            null
        }
    }
}
