package com.reguchatai.llamaandroid.model

sealed class ModelResult {
    data class Success(val modelPath: String) : ModelResult()
    data class Error(val message: String) : ModelResult()
    data class Loading(val progress: Float = 0f) : ModelResult()
    data class Progress(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progress: Float
    ) : ModelResult()
}