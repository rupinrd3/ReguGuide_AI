package com.reguchatai.llamaandroid.performance

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class BatteryOptimizer(private val context: Context) {
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val wakeLock: PowerManager.WakeLock? = powerManager.newWakeLock(
        PowerManager.PARTIAL_WAKE_LOCK,
        "LlamaApp:ModelProcessing"
    )

    fun getBatteryInfo(): Flow<BatteryInfo> = flow {
        val batteryStatus = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        batteryStatus?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val batteryPct = level * 100 / scale.toFloat()
            
            val status = when (it.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
                BatteryManager.BATTERY_STATUS_CHARGING -> BatteryStatus.CHARGING
                BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryStatus.DISCHARGING
                BatteryManager.BATTERY_STATUS_FULL -> BatteryStatus.FULL
                else -> BatteryStatus.UNKNOWN
            }

            emit(BatteryInfo(
                percentage = batteryPct,
                status = status,
                isLowBattery = batteryPct < LOW_BATTERY_THRESHOLD
            ))
        }
    }

    fun acquireWakeLock() {
        wakeLock?.acquire(10 * 60 * 1000L) // 10 minutes max
    }

    fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing wake lock", e)
        }
    }

    fun shouldOptimizeForBattery(): Boolean {
        val batteryStatus = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        
        return batteryStatus?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val batteryPct = level * 100 / scale.toFloat()
            
            batteryPct < LOW_BATTERY_THRESHOLD
        } ?: false
    }

    // fun handleError(error: Throwable) {
    //     Log.e(TAG, "Battery optimizer error", error)
    //     releaseWakeLock()
    // }

    companion object {
        private const val TAG = "BatteryOptimizer"
        private const val LOW_BATTERY_THRESHOLD = 20f
    }
}

enum class BatteryStatus {
    CHARGING,
    DISCHARGING,
    FULL,
    UNKNOWN
}

data class BatteryInfo(
    val percentage: Float,
    val status: BatteryStatus,
    val isLowBattery: Boolean
)