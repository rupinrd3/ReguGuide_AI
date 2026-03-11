package com.reguchatai.llamaandroid.data.db.dao

import android.util.Log
import androidx.room.*
import com.reguchatai.llamaandroid.data.db.entity.Message
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("""
        SELECT * FROM messages 
        WHERE chatId = :chatId 
        ORDER BY timestamp ASC, id ASC
    """)
    fun getMessagesForChat(chatId: String): Flow<List<Message>>

    @Query("SELECT COUNT(*) FROM messages WHERE id = :messageId")
    suspend fun messageExists(messageId: String): Int
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: Message)

    @Transaction
    suspend fun insertMessageIfNotExists(message: Message) {
        if (messageExists(message.id) == 0) {
            insertMessage(message)
        }
    }

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun deleteMessagesForChat(chatId: String)

    @Query("SELECT COUNT(*) FROM messages WHERE chatId = :chatId")
    suspend fun getMessageCount(chatId: String): Int

    @Query("DELETE FROM messages")
    suspend fun deleteAllMessages()

    @Query("""
        SELECT * FROM messages 
        WHERE chatId = :chatId 
        ORDER BY timestamp DESC 
        LIMIT 1
    """)
    suspend fun getLastMessage(chatId: String): Message?

    @Query("""
        SELECT * FROM messages 
        WHERE chatId = :chatId AND timestamp > :timestamp 
        ORDER BY timestamp ASC
    """)
    fun getMessagesSince(chatId: String, timestamp: Long): Flow<List<Message>>

    @Transaction
    suspend fun replaceMessage(message: Message) {
        deleteMessage(message.id)
        insertMessage(message)
    }

    @Transaction
    suspend fun insertOrUpdateMessage(message: Message): Boolean {
        return try {
            if (messageExists(message.id) > 0) {
                val contentUpdated = updateMessageContent(message.id, message.content) > 0
                val timestampUpdated = updateMessageTimestamp(message.id, message.timestamp) > 0
                contentUpdated && timestampUpdated
            } else {
                insertMessage(message)
                true
            }
        } catch (e: Exception) {
            Log.e("MessageDao", "Error in insertOrUpdateMessage", e)
            false
        }
    }

    @Transaction
    suspend fun updateMessageSafely(messageId: String, content: String, timestamp: Long): Boolean {
        val contentUpdate = updateMessageContent(messageId, content)
        val timestampUpdate = updateMessageTimestamp(messageId, timestamp)
        return contentUpdate > 0 && timestampUpdate > 0
    }

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("SELECT * FROM messages WHERE id = :messageId")
    suspend fun getMessageById(messageId: String): Message?

    @Query("UPDATE messages SET content = :content WHERE id = :messageId")
    suspend fun updateMessageContent(messageId: String, content: String): Int

    @Query("SELECT content FROM messages WHERE id = :messageId")
    suspend fun verifyMessageContent(messageId: String): String?

    @Query("SELECT 1 FROM messages WHERE id = :messageId AND content != ''")
    suspend fun verifyMessageExists(messageId: String): Boolean

    @Query("UPDATE messages SET timestamp = :timestamp WHERE id = :messageId")
    suspend fun updateMessageTimestamp(messageId: String, timestamp: Long): Int

}