package com.reguchatai.llamaandroid

import android.os.Bundle
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.lifecycle.SavedStateViewModelFactory
import androidx.navigation.compose.rememberNavController
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.data.AppPreferences
import com.reguchatai.llamaandroid.data.ConsentManager
import com.reguchatai.llamaandroid.llm.ModelProviderFactory
import com.reguchatai.llamaandroid.llm.model.BuildType
import com.reguchatai.llamaandroid.llm.model.ModelState
import com.reguchatai.llamaandroid.navigation.LlamaNavigation
import com.reguchatai.llamaandroid.navigation.NavigationViewModel
import com.reguchatai.llamaandroid.ui.chat.ChatViewModel
import com.reguchatai.llamaandroid.ui.components.*
import com.reguchatai.llamaandroid.ui.conversations.ConversationListViewModel
import com.reguchatai.llamaandroid.ui.theme.LlamaAndroidTheme
import com.reguchatai.llamaandroid.settings.SettingsViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import com.google.firebase.ktx.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ktx.initialize
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics


class MainActivity : ComponentActivity() {
    private companion object {
        const val MINIMUM_SPLASH_TIME = 1500L
        const val CURRENT_CHAT_ID_KEY = "current_chat_id"
        const val MODEL_INIT_TIMEOUT = 90000L
        private const val TAG = "MainActivity"
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private val chatViewModel: ChatViewModel by viewModels { 
        SavedStateViewModelFactory(application, this) 
    }
    private val settingsViewModel: SettingsViewModel by viewModels { 
        SavedStateViewModelFactory(application, this) 
    }
    private val navigationViewModel: NavigationViewModel by viewModels { 
        SavedStateViewModelFactory(application, this) 
    }
    private val conversationListViewModel: ConversationListViewModel by viewModels { 
        SavedStateViewModelFactory(application, this) 
    }

    private val consentManager by lazy { ConsentManager(this) }
    private val appPreferences by lazy { AppPreferences(this) }
    
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val modelScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    private var initializationJob: Job? = null
    private val _modelState = MutableStateFlow<ModelState>(ModelState.NotInstalled)
    private val _showSplash = MutableStateFlow(true)
    private val _hasConsented = MutableStateFlow(false)
    private val _showWelcome = MutableStateFlow(false)
    
    private var isModelInitialized = false
    private lateinit var firebaseAnalytics: FirebaseAnalytics

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
                firebaseAnalytics = Firebase.analytics
                Log.d(TAG, "Firebase Analytics initialized")
            } else {
                firebaseAnalytics = Firebase.analytics
                Log.d(TAG, "Firebase Analytics already initialized")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization error: ${e.message}", e)
        }
        
        setContent {
            val settings by settingsViewModel.settings.collectAsState()
            val modelState by _modelState.collectAsState()
            val showSplash by _showSplash.collectAsState()
            val hasConsented by _hasConsented.collectAsState()
            val showWelcome by _showWelcome.collectAsState()
            
            LaunchedEffect(Unit) {
                initializeAppState()
            }

            LlamaAndroidTheme(darkTheme = settings.isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when {
                        showSplash -> RDLoadingAnimation()
                        !hasConsented -> TermsOfUseDialog(onDismiss = ::handleConsent)
                        modelState is ModelState.Downloading -> {
                            val state = modelState as ModelState.Downloading
                            ModelDownloadScreen(
                                progress = state.progress,
                                bytesDownloaded = state.bytesDownloaded,
                                totalBytes = state.totalBytes
                            )
                        }
                        showWelcome -> WelcomeScreen(onGetStarted = { _showWelcome.value = false })
                        else -> {
                            val navController = rememberNavController()
                            LlamaNavigation(
                                navController = navController,
                                chatViewModel = chatViewModel,
                                conversationListViewModel = conversationListViewModel,
                                settingsViewModel = settingsViewModel,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleConsent(accepted: Boolean) {
        mainScope.launch {
            try {
                if (accepted) {
                    consentManager.setConsent(true)
                    _hasConsented.value = true
                } else {
                    finish()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving consent", e)
                finish()
            }
        }
    }

    private suspend fun initializeAppState() {
        coroutineScope {
            launch {
                delay(MINIMUM_SPLASH_TIME)
                _showSplash.value = false
            }

            launch {
                consentManager.hasConsented
                    .catch { e -> 
                        Log.e(TAG, "Error collecting consent", e)
                        _hasConsented.emit(false)
                    }
                    .collect { _hasConsented.value = it }
            }

            launch {
                _hasConsented.filter { it }.collect {
                    appPreferences.isFirstLaunch.collect { isFirst ->
                        if (isFirst) {
                            _showWelcome.value = true
                            appPreferences.setFirstLaunchComplete()
                        }
                    }
                }
            }

            launch { initializeModel() }
        }
    }

    private suspend fun initializeModel() {
        withContext(Dispatchers.IO) {
            try {
                withTimeout(MODEL_INIT_TIMEOUT) {
                    val modelProvider = ModelProviderFactory(application)
                        .createProvider(if (ModelConfig.DEV_MODE) BuildType.DEBUG else BuildType.RELEASE)
                    
                    modelProvider.getModel()
                        .catch { e ->
                            Log.e(TAG, "Model error", e)
                            _modelState.emit(ModelState.Error(e.message ?: "Unknown error"))
                        }
                        .collect { state ->
                            _modelState.value = state
                            isModelInitialized = state is ModelState.Ready
                        }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Model initialization error", e)
                _modelState.value = ModelState.Error(e.message ?: "Unknown error")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            navigationViewModel.clearNavigationState()
        }
        chatViewModel.onDestroy()
        initializationJob?.cancel()
        mainScope.cancel()
        modelScope.cancel()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(CURRENT_CHAT_ID_KEY, chatViewModel.currentChatId.value)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        savedInstanceState.getString(CURRENT_CHAT_ID_KEY)?.let { chatId ->
            chatViewModel.onCurrentChatIdRestored(chatId)
        }
    }

    override fun onPause() {
        super.onPause()
        chatViewModel.onAppBackground()
    }

    override fun onResume() {
        super.onResume()
        if (!isModelInitialized) {
            mainScope.launch {
                initializeModel()
            }
        }
    }
}