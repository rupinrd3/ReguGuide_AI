package com.reguchatai.llamaandroid.data.db.dao

import androidx.room.*
import com.reguchatai.llamaandroid.data.db.entity.Chat
import com.reguchatai.llamaandroid.data.db.entity.ChatWithMessages
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats ORDER BY timestamp DESC")
    fun getAllChats(): Flow<List<Chat>>

    @Query("SELECT * FROM chats WHERE id = :chatId")
    suspend fun getChatById(chatId: String): Chat?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: Chat)

    @Delete
    suspend fun deleteChat(chat: Chat)

    @Query("UPDATE chats SET lastMessage = :lastMessage, timestamp = :timestamp WHERE id = :chatId")
    suspend fun updateLastMessage(chatId: String, lastMessage: String, timestamp: Long)
    
    @Transaction
    @Query("SELECT * FROM chats WHERE id = :chatId")
    fun getChatWithMessages(chatId: String): Flow<ChatWithMessages?>

    @Query("UPDATE chats SET modelConfig = :config WHERE id = :chatId")
    suspend fun updateModelConfig(chatId: String, config: String)

    @Query("UPDATE chats SET systemPrompt = :systemPrompt WHERE id = :chatId")
    suspend fun updateSystemPrompt(chatId: String, systemPrompt: String)

    @Query("DELETE FROM chats")
    suspend fun deleteAllChats()

    @Query("SELECT COUNT(*) FROM chats")
    suspend fun getChatCount(): Int

    @Query("UPDATE chats SET title = :firstMessage WHERE id = :chatId AND title = 'New Chat'")
    suspend fun updateChatTitleIfDefault(chatId: String, firstMessage: String)

    @Transaction
    suspend fun replaceChatData(chat: Chat) {
        deleteChat(chat)
        insertChat(chat)
    }

    @Query("SELECT * FROM chats WHERE timestamp > :timestamp ORDER BY timestamp ASC")
    fun getChatsSince(timestamp: Long): Flow<List<Chat>>

    @Transaction
    suspend fun updateChat(chat: Chat) {
        insertChat(chat)
    }
}