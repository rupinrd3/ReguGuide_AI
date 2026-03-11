package com.reguchatai.llamaandroid.ui.chat

import com.reguchatai.llamaandroid.llm.model.ModelState
import java.util.UUID

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isProcessing: Boolean = false,
    val modelState: ModelState = ModelState.NotInstalled,
    val error: String? = null,
    val currentChatId: String? = null,
    val isGenerating: Boolean = false,
    val isModelInitialized: Boolean = false,
    val downloadProgress: DownloadProgress? = null,
    val activeExecutionId: String? = null,
    val generationSpeed: Float = 0f,
    val feedbackMessage: String? = null
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val initialTimestamp: Long = timestamp,  
    val isGenerating: Boolean = false,
    val generationState: GenerationState = GenerationState.None,
    val tokensPerSecond: Float = 0f
)

enum class GenerationState {
    None,
    Generating,
    Completed,
    Error
}

data class DownloadProgress(
    val progress: Float = 0f,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L
)