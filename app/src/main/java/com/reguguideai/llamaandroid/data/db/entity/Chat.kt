package com.reguchatai.llamaandroid.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "chats",
    indices = [Index("timestamp")]
)
data class Chat(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Chat",
    val lastMessage: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val systemPrompt: String? = null,
    val modelConfig: String? = null
) {
    companion object {
        fun createEmpty() = Chat(
            title = "New Chat"
        )
    }
}