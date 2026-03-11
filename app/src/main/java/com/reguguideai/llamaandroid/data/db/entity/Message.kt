package com.reguchatai.llamaandroid.data.db.entity

import androidx.room.*
import java.util.UUID

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = Chat::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("chatId"),
        Index("timestamp")
    ]
)
data class Message(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    
    @ColumnInfo(name = "chatId")
    val chatId: String,
    
    @ColumnInfo(name = "content")
    val content: String,
    
    @ColumnInfo(name = "isUserMessage")
    val isUserMessage: Boolean,
    
    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),
    
    @ColumnInfo(name = "metadata")
    val metadata: String? = null
) {
    companion object {
        fun createUserMessage(chatId: String, content: String) = Message(
            chatId = chatId,
            content = content,
            isUserMessage = true
        )

        fun createAssistantMessage(chatId: String, content: String) = Message(
            chatId = chatId,
            content = content,
            isUserMessage = false
        )
    }
}