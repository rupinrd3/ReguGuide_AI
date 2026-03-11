package com.reguchatai.llamaandroid.cache

import android.content.Context
import android.util.LruCache
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.io.File

private val Context.cacheDataStore by preferencesDataStore(name = "cache_preferences")

class CacheManager(
    private val context: Context,
    maxMemoryPercentage: Float = 0.25f // Use 25% of available memory for cache
) {
    private val maxMemory = (Runtime.getRuntime().maxMemory() * maxMemoryPercentage).toLong()
    private val memoryCache = LruCache<String, Any>(maxMemory.toInt())
    private val cacheDir = File(context.cacheDir, "llama_cache")
    
    private val lastCleanupKey = longPreferencesKey("last_cleanup_timestamp")
    private val maxCacheAge = 7 * 24 * 60 * 60 * 1000L // 7 days

    init {
        cacheDir.mkdirs()
    }

    suspend fun put(key: String, value: Any) {
        when (value) {
            is ByteArray -> saveToDisk(key, value)
            else -> memoryCache.put(key, value)
        }
        performMaintenanceIfNeeded()
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> get(key: String, type: Class<T>): T? {
        return when {
            type == ByteArray::class.java -> loadFromDisk(key) as T?
            else -> memoryCache.get(key) as T?
        }
    }

    private fun saveToDisk(key: String, data: ByteArray) {
        val file = File(cacheDir, key.hashCode().toString())
        file.writeBytes(data)
    }

    private fun loadFromDisk(key: String): ByteArray? {
        val file = File(cacheDir, key.hashCode().toString())
        return if (file.exists()) file.readBytes() else null
    }

    internal suspend fun performMaintenanceIfNeeded() {
        val preferences = context.cacheDataStore.data.first()
        val lastCleanup = preferences[lastCleanupKey] ?: 0L
        val currentTime = System.currentTimeMillis()

        if (currentTime - lastCleanup > 24 * 60 * 60 * 1000) { // Daily cleanup
            cleanupCache()
            context.cacheDataStore.edit { settings ->
                settings[lastCleanupKey] = currentTime
            }
        }
    }

    private fun cleanupCache() {
        val currentTime = System.currentTimeMillis()
        
        // Cleanup disk cache
        cacheDir.listFiles()?.forEach { file ->
            if (currentTime - file.lastModified() > maxCacheAge) {
                file.delete()
            }
        }

        // Trim memory cache if needed
        val usedMemory = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
        if (usedMemory > maxMemory * 0.8) { // If using more than 80% of allocated cache
            memoryCache.trimToSize((maxMemory * 0.6).toInt()) // Trim to 60%
        }
    }

    fun clear() {
        memoryCache.evictAll()
        cacheDir.deleteRecursively()
        cacheDir.mkdirs()
    }
}