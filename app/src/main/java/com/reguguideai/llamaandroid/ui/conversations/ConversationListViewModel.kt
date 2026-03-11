package com.reguchatai.llamaandroid.ui.conversations

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reguchatai.llamaandroid.LlamaApplication
import com.reguchatai.llamaandroid.data.db.entity.Chat
import com.reguchatai.llamaandroid.error.AppError
import com.reguchatai.llamaandroid.util.Result
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ConversationListViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = getApplication<LlamaApplication>().chatRepository
    private val errorHandler = getApplication<LlamaApplication>().errorHandler

    private val _uiState = MutableStateFlow(ConversationListUiState())
    val uiState: StateFlow<ConversationListUiState> = _uiState.asStateFlow()

    init {
        loadChats()
    }

    fun loadChats() {
        viewModelScope.launch {
            try {
                repository.getAllChats()
                    .onStart { 
                        updateState(isLoading = true) 
                    }
                    .catch { e ->
                        handleError(e)
                    }
                    .collect { result ->
                        when (result) {
                            is Result.Success -> updateState(
                                chats = result.data,
                                isLoading = false
                            )
                            is Result.Error -> handleError(result.exception)
                            is Result.Loading -> updateState(isLoading = true)
                        }
                    }
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            try {
                updateState(isLoading = true)
                when (val result = repository.deleteChat(chatId)) {
                    is Result.Success -> {
                        // Refresh chat list after deletion
                        loadChats()
                    }
                    is Result.Error -> handleError(result.exception)
                    is Result.Loading -> { /* Already handling loading state */ }
                }
            } catch (e: Exception) {
                handleError(e)
            } finally {
                updateState(isLoading = false)
            }
        }
    }

    fun clearError() {
        updateState(error = null)
    }

    fun retryLastAction() {
        loadChats()
    }

    private fun handleError(error: Throwable) {
        Log.e(TAG, "Error in ConversationListViewModel", error)
        val appError = when (error) {
            is AppError -> error
            else -> AppError.GeneralError(
                message = error.message ?: "Unknown error occurred",
                cause = error
            )
        }
        updateState(
            error = appError.userMessage,
            isLoading = false
        )
    }

    private fun updateState(
        chats: List<Chat> = uiState.value.chats,
        isLoading: Boolean = uiState.value.isLoading,
        error: String? = null
    ) {
        _uiState.value = ConversationListUiState(
            chats = chats,
            isLoading = isLoading,
            error = error
        )
    }

    companion object {
        private const val TAG = "ConversationListVM"
    }
}

data class ConversationListUiState(
    val chats: List<Chat> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)