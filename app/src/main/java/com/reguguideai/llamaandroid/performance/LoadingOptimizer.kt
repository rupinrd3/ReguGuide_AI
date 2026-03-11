package com.reguchatai.llamaandroid.performance

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

class LoadingOptimizer(private val context: Context) {
    private val isPreloading = AtomicBoolean(false)
    private val preloadedFiles = mutableSetOf<String>()

    suspend fun preloadResources(resources: List<String>) {
        if (isPreloading.get()) return
        isPreloading.set(true)

        try {
            withContext(Dispatchers.IO) {
                resources.forEach { resource ->
                    if (resource !in preloadedFiles) {
                        // Preload resource
                        context.assets.open(resource).use { input ->
                            File(context.cacheDir, resource).outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        preloadedFiles.add(resource)
                    }
                }
            }
        } finally {
            isPreloading.set(false)
        }
    }

    fun shouldPreload(): Boolean {
        val connectivityManager = 
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        
        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        
        return capabilities?.let {
            it.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) &&
                    it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } ?: false
    }

    suspend fun handleError(error: Throwable) {
        Log.e(TAG, "Loading optimizer error", error)
        clearPreloadedResources()
    }

    fun clearPreloadedResources() {
        preloadedFiles.forEach { resource ->
            File(context.cacheDir, resource).delete()
        }
        preloadedFiles.clear()
    }

    companion object {
        private const val TAG = "LoadingOptimizer"         
    }
}