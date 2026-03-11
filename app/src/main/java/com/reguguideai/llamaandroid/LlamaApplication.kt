package com.reguchatai.llamaandroid

import android.app.Application
import android.util.Log
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.reguchatai.llamaandroid.data.db.ChatDatabase
import com.reguchatai.llamaandroid.llm.LlamaManager
import com.reguchatai.llamaandroid.llm.model.ModelInitializer
import com.reguchatai.llamaandroid.data.repository.ChatRepository
import com.reguchatai.llamaandroid.error.ErrorHandler
import com.reguchatai.llamaandroid.error.AppError
import com.reguchatai.llamaandroid.performance.*
import com.reguchatai.llamaandroid.cache.CacheManager
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.llm.ModelProviderFactory
import com.reguchatai.llamaandroid.settings.SettingsManager
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import com.reguchatai.llamaandroid.llm.model.BuildType
import com.reguchatai.llamaandroid.feedback.FirebaseFeedbackManager
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.FirebaseApp
import com.google.firebase.ktx.Firebase

class LlamaApplication : Application() {
    private val database by lazy { ChatDatabase.getDatabase(this) }
    private val llamaManager by lazy { 
        val provider = ModelProviderFactory(this).createProvider(
            if (ModelConfig.DEV_MODE) BuildType.DEBUG else BuildType.RELEASE
        )
        LlamaManager(this, provider)
    }
    private val modelInitializer by lazy { ModelInitializer(this) }
    val feedbackManager by lazy { 
        FirebaseFeedbackManager(applicationContext)
    }
    
    // Single declaration of errorHandler
    val errorHandler by lazy { ErrorHandler(this) }
    val settingsManager: SettingsManager by lazy { 
        SettingsManager(applicationContext)  // Use applicationContext explicitly
    }
    
    val chatRepository by lazy { 
        ChatRepository(
            database = database,
            llamaManager = llamaManager,
            json = Json {
                ignoreUnknownKeys = true
                prettyPrint = true
            }
        )
    }

    lateinit var cacheManager: CacheManager
    lateinit var performanceMonitor: PerformanceMonitor
    lateinit var batteryOptimizer: BatteryOptimizer
    lateinit var loadingOptimizer: LoadingOptimizer
    lateinit var firebaseAnalytics: FirebaseAnalytics

    override fun onCreate() {
        try {
            super.onCreate()
            // Set Vulkan device to use the first available GPU
            // System.setProperty("GGML_VULKAN_DEVICE", "0")
            
            Log.d(TAG, "Application onCreate started")

            // Initialize Firebase Analytics
            FirebaseApp.initializeApp(this)
            firebaseAnalytics = Firebase.analytics
            Log.d(TAG, "Firebase Analytics initialized")
            
            initializeComponents()
            setupPerformanceMonitoring()
            
            Log.d(TAG, "Application onCreate completed")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize application", e)
            errorHandler.handleError(e)
        }
    }

    private fun initializeComponents() {
        try {
            // Log device CPU information for diagnostics
            try {
                val cpuInfo = Runtime.getRuntime().exec("cat /proc/cpuinfo").inputStream.bufferedReader().use { it.readText() }
                Log.d(TAG, "CPU Information: ${cpuInfo.lines().filter { it.contains("model name") || it.contains("Processor") }.joinToString("; ")}")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read CPU info", e)
            }
            
            cacheManager = CacheManager(this)
            performanceMonitor = PerformanceMonitor(this)
            batteryOptimizer = BatteryOptimizer(this)
            loadingOptimizer = LoadingOptimizer(this)
        } catch (e: Exception) {
            Log.e(TAG, "Component initialization failed", e)
            throw AppError.StateError("Failed to initialize components", e)
        }
    }

    private fun setupPerformanceMonitoring() {
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            performanceMonitor.monitorPerformance { alert ->
                when (alert) {
                    is PerformanceAlert.LowMemory -> handleLowMemory()
                    is PerformanceAlert.HighMemoryUsage -> handleHighMemoryUsage()
                    is PerformanceAlert.HighBatteryUsage -> handleHighBatteryUsage()
                }
            }
        }
    }

    private fun handleLowMemory() {
        cacheManager.clear()
        loadingOptimizer.clearPreloadedResources()
        System.gc()
    }

    private fun handleHighMemoryUsage() {
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            cacheManager.performMaintenanceIfNeeded()
        }
    }

    private fun handleHighBatteryUsage() {
        if (batteryOptimizer.shouldOptimizeForBattery()) {
            batteryOptimizer.acquireWakeLock()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        try {
            handleLowMemory()
        } catch (e: Exception) {
            Log.e(TAG, "Error handling low memory", e)
            errorHandler.handleError(e)
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        try {
            runBlocking {
                cleanup()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during termination", e)
        }
    }

    private suspend fun cleanup() {
        withContext(Dispatchers.IO) {
            ChatDatabase.destroyInstance()
            cacheManager.clear()
            loadingOptimizer.clearPreloadedResources()
            batteryOptimizer.releaseWakeLock()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            handleLowMemory()
        }
    }

    companion object {
        private const val TAG = "LlamaApplication"
        private const val TRIM_MEMORY_RUNNING_LOW = 10
    }

}