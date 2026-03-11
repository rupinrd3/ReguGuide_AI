package com.reguchatai.llamaandroid.ui.chat

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.reguchatai.llamaandroid.LlamaApplication
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.data.db.entity.Message
import com.reguchatai.llamaandroid.error.AppError
import com.reguchatai.llamaandroid.llm.LlamaCallback
import com.reguchatai.llamaandroid.llm.model.ModelState
import com.reguchatai.llamaandroid.navigation.NavRoutes
import com.reguchatai.llamaandroid.performance.MemoryCheckResult
import com.reguchatai.llamaandroid.util.Result
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.cancelAndJoin
import java.util.concurrent.atomic.AtomicReference
import com.reguchatai.llamaandroid.ui.components.ReportType

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val app = getApplication<LlamaApplication>()
    private val repository = app.chatRepository
    private val _uiState = MutableStateFlow(ChatUiState())
    private val stateUpdateMutex = Mutex()
    private var activeConversationId: AtomicReference<String?> = AtomicReference(null)

    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()
    private val _currentChatId = MutableStateFlow<String?>(null)
    private var previousChatId: String? = null
    val currentChatId: StateFlow<String?> = _currentChatId.asStateFlow()
    private var chatObservationJob: Job? = null
    private var isModelReady = false
    private val feedbackManager = app.feedbackManager

    companion object {
        private const val TAG = "ChatViewModel"
        private const val MODEL_INIT_TIMEOUT = 90_000L // 90 seconds
        private const val GENERATION_TIMEOUT = 180_000L // 3 minutes
        private const val MEMORY_THRESHOLD = 0.8 // 80% of max memory
    }

    init {
        viewModelScope.launch {
            try {
                updateState(modelState = ModelState.NotInstalled)
                initializeModel()
                observeCurrentChat()
            } catch (e: Exception) {
                Log.e(TAG, "Initialization failed", e)
                handleError(AppError.StateError(
                    message = "Failed to initialize app state",
                    cause = e
                ))
            }
        }
    }

    private suspend fun checkMemoryAvailable(): Boolean = withContext(Dispatchers.Default) {
        val runtime = Runtime.getRuntime()
        val usedMemory = runtime.totalMemory() - runtime.freeMemory()
        val maxMemory = runtime.maxMemory()
        val isMemoryAvailable = usedMemory < maxMemory * MEMORY_THRESHOLD 
        
        if (!isMemoryAvailable) {
            Log.w(TAG, "Memory usage too high: ${usedMemory / 1024 / 1024}MB")
        }
        
        isMemoryAvailable
    }


    private suspend fun initializeModel() {
        withContext(NonCancellable) {
            try {
                if (!checkMemoryAvailable()) {
                    throw AppError.ResourceError(message = "Insufficient memory", null)
                }

                Log.d(TAG, "Starting model initialization")
                withTimeout(90_000L) {
                    when (val result = repository.initializeModel()) {
                        is Result.Success -> {
                            isModelReady = true
                            updateState(
                                modelState = ModelState.Ready(result.data),
                                isModelInitialized = true,
                                isProcessing = false
                            )
                        }
                        is Result.Error -> throw result.exception
                        is Result.Loading -> updateState(isProcessing = true)
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    throw AppError.ModelError("Model initialization interrupted", e)
                }
                handleError(when (e) {
                    is AppError -> e
                    else -> AppError.ModelError("Model initialization failed", e)
                })
            }
        }
    }

        
    private suspend fun observeCurrentChat() {
        chatObservationJob?.cancelAndJoin()

        _currentChatId.value?.let { chatId ->
            chatObservationJob = viewModelScope.launch {
                try {
                    repository.getChatWithMessages(chatId)
                        .catch { e -> handleError(e) }
                        .distinctUntilChanged()
                        .collect { result ->
                            when (result) {
                                is Result.Success -> {
                                    // First, get all persisted messages and remove duplicates.
                                    val persistedMessages = result.data.messages
                                        .distinctBy { it.id }
                                        .map { message ->
                                            ChatMessage(
                                                id = message.id,
                                                text = message.content,
                                                isUser = message.isUserMessage,
                                                timestamp = message.timestamp,
                                                // Mark as generating if it's an assistant message with empty content and we're still generating.
                                                isGenerating = !message.isUserMessage && 
                                                            message.content.isEmpty() && 
                                                            _uiState.value.isGenerating
                                            )
                                        }

                                    // Get currently generating message if any.
                                    val generatingMessage = _uiState.value.messages
                                        .find { it.isGenerating }

                                    // Combine persisted messages and the generating message if needed.
                                    val combinedMessages = if (generatingMessage != null && 
                                        !persistedMessages.any { it.id == generatingMessage.id }) {
                                        persistedMessages + generatingMessage
                                    } else {
                                        persistedMessages
                                    }

                                    // Sort messages (your existing sort logic).
                                    val finalMessages = combinedMessages.sortedBy { 
                                        it.timestamp * 10 + (if (it.isUser) 0 else 1)
                                    }

                                    // *** New filtering step: ***
                                    // Remove any assistant message (isUser == false) that has empty text, provided it is not in generating state.
                                    val finalMessagesFiltered = finalMessages.filter { 
                                        it.isUser || it.text.isNotBlank() || it.isGenerating
                                    }

                                    updateState(
                                        messages = finalMessagesFiltered,
                                        isProcessing = false,
                                        currentChatId = chatId
                                    )
                                }
                                is Result.Error -> handleError(result.exception)
                                is Result.Loading -> updateState(isProcessing = true)
                            }
                        }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    handleError(e)
                }
            }
        }
    }



    fun onMessageSent(text: String) {
        if (text.isBlank() || !isModelReady || _uiState.value.isGenerating) return

        viewModelScope.launch {
            updateState(inputText = "", isGenerating = true)

            try {
                if (!checkMemoryAvailable()) {
                    handleError(AppError.ResourceError("Insufficient memory", null))
                    return@launch
                }

                val chatId = _currentChatId.value ?: when (val result = createChat()) {
                    is Result.Success -> {
                        _currentChatId.value = result.data
                        result.data
                    }
                    else -> return@launch
                }

                val now = System.currentTimeMillis()
                val userMessage = Message(
                    chatId = chatId,
                    content = text,
                    isUserMessage = true,
                    timestamp = now
                )

                when (val saveUser = repository.saveMessage(userMessage)) {
                    is Result.Error -> {
                        handleError(saveUser.exception)
                        return@launch
                    }
                    else -> {}
                }

                val botMessageId = UUID.randomUUID().toString()
                val botPlaceholder = Message(
                    id = botMessageId,
                    chatId = chatId,
                    content = "",
                    isUserMessage = false,
                    timestamp = now + 1
                )

                when (val savePlaceholder = repository.saveMessage(botPlaceholder)) {
                    is Result.Error -> {
                        handleError(savePlaceholder.exception)
                        return@launch
                    }
                    else -> {}
                }

                processMessageAndResponse(chatId, text, botMessageId)
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }


    private suspend fun processMessageAndResponse(chatId: String, text: String, botMessageId: String) {
        val responseBuilder = StringBuilder()
        val callback = createLlamaCallback(chatId, botMessageId, responseBuilder, text)
        try {
            withTimeout(GENERATION_TIMEOUT) {
                val settings = app.settingsManager.settings.first()
                val validatedMaxTokens = settings.maxTokens.coerceIn(
                    ModelConfig.MIN_RESPONSE_TOKENS,
                    ModelConfig.MAX_RESPONSE_TOKENS
                )

                // initialize conversation context
                repository.startConversation(chatId)
                // Fetch messages from the repository
                val messages = when (val result = repository.getMessagesForChat(chatId)) {
                    is Result.Success -> result.data
                    is Result.Error -> throw result.exception
                    is Result.Loading -> emptyList() // Use emptyList() for loading state
                }

                repository.processUserMessage(
                    chatId = chatId,
                    userMessage = text,
                    maxTokens = validatedMaxTokens,
                    callback = callback,
                    systemRole = settings.systemRole
                )
            }
        } catch (e: Exception) {
            handleError(e)
        }
    }

    private fun createLlamaCallback(
        chatId: String,
        messageId: String,
        responseBuilder: StringBuilder,
        originalQuery: String
    ): LlamaCallback = object : LlamaCallback {
        override fun onToken(token: String) {
            if (_uiState.value.isGenerating) {
                viewModelScope.launch {
                    responseBuilder.append(token)
                    // Update the assistant placeholder with the current generated text.
                    updateGeneratingMessage(messageId, responseBuilder.toString())
                }
            }
        }

        override fun onError(error: Throwable) {
            viewModelScope.launch {
                handleError(AppError.ModelError(error.message ?: "Error", error))
                updateState(isGenerating = false)
            }
        }

        override fun onComplete() {
            viewModelScope.launch(Dispatchers.IO) {
                withContext(NonCancellable) {
                    // Get the full generated text.
                    val rawResponse = responseBuilder.toString()
                    // Remove any lines that start with "Human:" or "Assistant:" (in multiline mode).
                    val cleanedResponse = rawResponse.replace(Regex("(?m)^\\s*(Human:|Assistant:)\\s*"), "").trim()
                    // If the cleaned response equals the original query (ignoring case) or is blank,
                    // then set the final response to empty to avoid duplicates.
                    val finalResponseToSave = if (cleanedResponse.equals(originalQuery, ignoreCase = true) || cleanedResponse.isBlank()) {
                        ""
                    } else {
                        cleanedResponse
                    }

                    Log.d(TAG, "LLM generation complete, cleaned response: $finalResponseToSave")

                    try {
                        val result = withTimeout(5000) {
                            repository.saveAssistantResponse(
                                chatId,
                                finalResponseToSave,
                                messageId
                            )
                        }

                        when (result) {
                            is Result.Success -> {
                                withContext(Dispatchers.Main) {
                                    // Update the assistant placeholder with the final cleaned response.
                                    updateGeneratingMessage(messageId, finalResponseToSave, isGenerating = false)
                                    updateState(isGenerating = false)
                                }
                            }
                            is Result.Error -> {
                                withContext(Dispatchers.Main) {
                                    handleError(result.exception)
                                    updateState(isGenerating = false)
                                }
                            }
                            else -> { }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            handleError(e)
                            updateState(isGenerating = false)
                        }
                    }
                }
            }
        }

        override fun onSpeed(tokensPerSecond: Float) {
            viewModelScope.launch {
                updateState(generationSpeed = tokensPerSecond)
            }
        }
    }

    

    fun onCurrentChatIdRestored(chatId: String) {
        if (_currentChatId.value == chatId) return
        
        viewModelScope.launch {
            try {
                // First stop any ongoing generation
                if (uiState.value.isGenerating) {
                    updateState(isGenerating = false)
                    repository.stopGeneration()
                    updateState(
                        isProcessing = false,
                        activeExecutionId = null
                    )
                }

                // Clear UI state for new chat
                updateState(messages = emptyList())
                
                // Reset context and initialize for new chat
                _currentChatId.value = chatId
                previousChatId = null
                repository.cleanup()
                repository.initializeModel()
                observeCurrentChat()
            } catch (e: Exception) {
                Log.e(TAG, "Error switching chats", e)
                handleError(e)
            }
        }
    }



    fun stopGeneration() {
        viewModelScope.launch {
            try {
                // First update UI state to show we're stopping
                updateState(isGenerating = false)
                
                // Then stop the actual generation
                repository.stopGeneration()
                
                // Update processing state
                updateState(
                    isProcessing = false,
                    activeExecutionId = null  // Clear active execution
                )
            } catch (e: Exception) {
                // Handle error but don't show to user since we're stopping anyway
                Log.e(TAG, "Error stopping generation", e)
                // Ensure states are reset even if error occurs
                updateState(
                    isGenerating = false,
                    isProcessing = false,
                    activeExecutionId = null
                )
            }
        }
    }

    private suspend fun createChat(): Result<String> {
        return try {
            repository.createNewChat()
        } catch (e: Exception) {
            handleError(e)
            Result.Error(e)
        }
    }

    fun createChat(onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            when (val result = createChat()) {
                is Result.Success -> onSuccess(result.data)
                is Result.Error -> handleError(result.exception)
                is Result.Loading -> { /* Ignore */ }
            }
        }
    }

    fun clearCurrentChat() {
        viewModelScope.launch {
            _currentChatId.value?.let { chatId ->
                try {
                    repository.deleteChat(chatId)
                    createChat()
                } catch (e: Exception) {
                    handleError(e)
                }
            }
        }
    }

    fun navigateToChat(navController: NavController, chatId: String) {
        try {
            val route = NavRoutes.Chat.createRoute(chatId)
            navController.navigate(route)
        } catch (e: Exception) {
            Log.e(TAG, "Navigation failed", e)
            handleError(AppError.NavigationError(
                message = "Failed to navigate to chat",
                cause = e
            ))
        }
    }


    private suspend fun updateGeneratingMessage(messageId: String, newText: String, isGenerating: Boolean = true) {
        val currentMessages = _uiState.value.messages.toMutableList()
        val index = currentMessages.indexOfFirst { it.id == messageId }
        if (index != -1) {
            currentMessages[index] = currentMessages[index].copy(
                text = newText,
                isGenerating = isGenerating
            )
            updateState(
                messages = currentMessages,
                isGenerating = isGenerating
            )
        }
    }



    fun onInputTextChanged(text: String) {
        viewModelScope.launch {
            updateState(inputText = text)
        }
    }

    fun retryModelInitialization() {
        viewModelScope.launch {
            initializeModel()
        }
    }

    private fun handleError(error: Throwable) {
        Log.e(TAG, "Error in ChatViewModel", error)
        val appError = when (error) {
            is AppError -> error
            else -> AppError.GeneralError(
                message = error.message ?: "Unknown error occurred",
                cause = error
            )
        }
        viewModelScope.launch {
            updateState(
                error = appError.localizedMessage,
                isProcessing = false,
                isGenerating = false
            )
        }
    }

    fun onDestroy() {
        viewModelScope.launch {
            try {
                repository.cleanup()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    private suspend fun updateState(
            messages: List<ChatMessage> = _uiState.value.messages,
            inputText: String = _uiState.value.inputText,
            isProcessing: Boolean = _uiState.value.isProcessing,
            modelState: ModelState = _uiState.value.modelState,
            error: String? = null,
            isModelInitialized: Boolean = _uiState.value.isModelInitialized,
            currentChatId: String? = _uiState.value.currentChatId,
            isGenerating: Boolean = _uiState.value.isGenerating,
            activeExecutionId: String? = _uiState.value.activeExecutionId,
            generationSpeed: Float = _uiState.value.generationSpeed,
            feedbackMessage: String? = _uiState.value.feedbackMessage
        ) {
            stateUpdateMutex.withLock {
                _uiState.value = ChatUiState(
                    messages = messages,
                    inputText = inputText,
                    isProcessing = isProcessing,
                    modelState = modelState,
                    error = error,
                    isModelInitialized = isModelInitialized,
                    currentChatId = currentChatId,
                    isGenerating = isGenerating,
                    activeExecutionId = activeExecutionId,
                    generationSpeed = generationSpeed,
                    feedbackMessage = feedbackMessage
                )
            }
        }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            chatObservationJob?.cancelAndJoin()
            repository.cleanup()
        }
    }

    fun onAppBackground() {
        viewModelScope.launch {
            try {
                // Only cleanup if low memory
                if (app.performanceMonitor.checkMemoryBeforeOperation() 
                    is MemoryCheckResult.InsufficientMemory) {
                    repository.cleanup()
                    updateState(
                        modelState = ModelState.NotInstalled,
                        isModelInitialized = false
                    )
                }
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun submitReport(reportType: ReportType, comments: String, reportedMessage: ChatMessage?) {
        viewModelScope.launch {
            try {
                if (reportedMessage == null) {
                    Log.w(TAG, "Cannot submit report: no message selected")
                    return@launch
                }
                
                // Use the current active chat ID instead of generating a new one
                val chatId = _currentChatId.value ?: return@launch
                
                feedbackManager.submitFeedback(
                    reportType = reportType,
                    message = comments,
                    reportedMessageText = reportedMessage.text,
                    chatId = chatId
                )
                
                // Show success message to user
                updateState(
                    feedbackMessage = "Thank you for your feedback. We'll review this content."
                )
                
                // Clear the feedback message after a delay
                delay(3000)
                updateState(feedbackMessage = null)
                
            } catch (e: Exception) {
                Log.e(TAG, "Error submitting report", e)
                handleError(e)
            }
        }
    }

    fun clearFeedbackMessage() {
        viewModelScope.launch {
            updateState(feedbackMessage = null)
        }
    }
}