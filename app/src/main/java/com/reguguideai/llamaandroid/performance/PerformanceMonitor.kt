package com.reguchatai.llamaandroid.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Process
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.max
import com.reguchatai.llamaandroid.error.AppError

class PerformanceMonitor(private val context: Context) {
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private var lastMemoryCheck = 0L
    
    fun getMemoryInfo(): Flow<MemoryInfo> = flow {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        
        val processMemoryInfo = activityManager.getProcessMemoryInfo(intArrayOf(Process.myPid()))
        val appMemory = processMemoryInfo[0].totalPss * 1024L // Convert to bytes
        
        // Calculate available memory for LLM
        val totalRam = memInfo.totalMem
        val availableRam = memInfo.availMem
        val safeMemoryLimit = calculateSafeMemoryLimit(totalRam)
        
        emit(MemoryInfo(
            availableMemory = availableRam,
            totalMemory = totalRam,
            lowMemory = memInfo.lowMemory,
            appMemoryUsage = appMemory,
            safeMemoryLimit = safeMemoryLimit
        ))
    }

    private fun calculateSafeMemoryLimit(totalRam: Long): Long {
        // For 8GB+ devices, allow using up to 60% of total RAM
        // For devices with less RAM, use a more conservative 40%
        val ramInGB = totalRam / (1024L * 1024L * 1024L)
        return if (ramInGB >= 8) {
            (totalRam * 0.6).toLong() // 60% of total RAM
        } else {
            (totalRam * 0.4).toLong() // 40% of total RAM
        }
    }

    suspend fun checkMemoryBeforeOperation(): MemoryCheckResult {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastMemoryCheck < MEMORY_CHECK_INTERVAL) {
            return MemoryCheckResult.Success
        }
        
        lastMemoryCheck = currentTime
        
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        
        val totalRam = memInfo.totalMem
        val availableRam = memInfo.availMem
        val ramInGB = totalRam / (1024L * 1024L * 1024L)
        
        // Critical memory check - only prevent operation if memory is very low
        if (availableRam < MINIMUM_REQUIRED_MEMORY) {
            return MemoryCheckResult.InsufficientMemory(
                available = availableRam,
                required = MINIMUM_REQUIRED_MEMORY
            )
        }

        // For 8GB+ devices, be more lenient with memory usage
        val memoryThreshold = if (ramInGB >= 8) {
            max(MINIMUM_REQUIRED_MEMORY, totalRam / 5) // At least 20% free
        } else {
            max(MINIMUM_REQUIRED_MEMORY, totalRam / 3) // At least 33% free
        }

        return if (availableRam < memoryThreshold) {
            MemoryCheckResult.Warning(
                available = availableRam,
                recommended = memoryThreshold
            )
        } else {
            MemoryCheckResult.Success
        }
    }

    fun monitorPerformance(onThreshold: (PerformanceAlert) -> Unit) {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        
        // Only alert if memory is critically low
        if (memInfo.availMem < MINIMUM_REQUIRED_MEMORY) {
            onThreshold(PerformanceAlert.LowMemory)
            return
        }
        
        // For high memory usage, consider device's total RAM
        val totalRamGB = memInfo.totalMem / (1024L * 1024L * 1024L)
        val highMemoryThreshold = if (totalRamGB >= 8) {
            memInfo.totalMem * 7 / 10 // 70% for 8GB+ devices
        } else {
            memInfo.totalMem * 6 / 10 // 60% for smaller devices
        }
        
        val processMemoryInfo = activityManager.getProcessMemoryInfo(intArrayOf(Process.myPid()))
        val appMemory = processMemoryInfo[0].totalPss * 1024L
        
        if (appMemory > highMemoryThreshold) {
            onThreshold(PerformanceAlert.HighMemoryUsage)
        }
    }

    suspend fun cleanup() {
        try {
            // Release resources
        } catch (e: Exception) {
            Log.e(TAG, "Error during cleanup", e)
            throw AppError.ResourceError(
                message = "Failed to cleanup performance monitor",
                cause = e
            )
        }
    }

    companion object {
        private const val TAG = "PerformanceMonitor"
        private const val MEMORY_CHECK_INTERVAL = 1000L // 1 second
        private const val MINIMUM_REQUIRED_MEMORY = 500L * 1024L * 1024L // 500MB minimum free
    }
}

data class MemoryInfo(
    val availableMemory: Long,
    val totalMemory: Long,
    val lowMemory: Boolean,
    val appMemoryUsage: Long,
    val safeMemoryLimit: Long
)

sealed class MemoryCheckResult {
    object Success : MemoryCheckResult()
    data class Warning(
        val available: Long,
        val recommended: Long
    ) : MemoryCheckResult()
    data class InsufficientMemory(
        val available: Long,
        val required: Long
    ) : MemoryCheckResult()
}

sealed class PerformanceAlert {
    object LowMemory : PerformanceAlert()
    object HighMemoryUsage : PerformanceAlert()
    object HighBatteryUsage : PerformanceAlert()
}