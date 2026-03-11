package com.reguchatai.llamaandroid.feedback

import android.content.Context
import android.util.Log
import com.reguchatai.llamaandroid.ui.components.ReportType
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FirebaseFeedbackManager(private val context: Context) {
    private val _feedbackState = MutableStateFlow<FeedbackState>(FeedbackState.Idle)
    val feedbackState: StateFlow<FeedbackState> = _feedbackState.asStateFlow()
    
    private val db = Firebase.firestore
    private val reportsCollection = db.collection("content_reports")
    
    companion object {
        private const val TAG = "FirebaseFeedbackManager"
    }
    
    suspend fun submitFeedback(
        reportType: ReportType,
        message: String,
        reportedMessageText: String,
        chatId: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            _feedbackState.value = FeedbackState.Submitting
            
            // Prepare the report data
            val timestamp = System.currentTimeMillis()
            val reportId = UUID.randomUUID().toString()
            
            val reportData = hashMapOf(
                "id" to reportId,
                "timestamp" to timestamp,
                "formattedDate" to SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp)),
                "reportType" to reportType.name,
                "reportTypeDisplay" to reportType.displayName,
                "userComment" to message,
                "reportedContent" to reportedMessageText,
                "chatId" to chatId,
                "status" to "new"
            )
            
            // Submit to Firestore
            reportsCollection.document(reportId)
                .set(reportData)
                .await()
            
            Log.d(TAG, "Feedback successfully submitted to Firebase: $reportId")
            _feedbackState.value = FeedbackState.Success
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error submitting feedback to Firebase", e)
            _feedbackState.value = FeedbackState.Error("Failed to submit feedback: ${e.message}")
            false
        }
    }
    
    fun resetState() {
        _feedbackState.value = FeedbackState.Idle
    }
}

sealed class FeedbackState {
    object Idle : FeedbackState()
    object Submitting : FeedbackState()
    object Success : FeedbackState()
    data class Error(val message: String) : FeedbackState()
}