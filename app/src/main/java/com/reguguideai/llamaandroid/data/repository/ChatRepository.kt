package com.reguchatai.llamaandroid.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.reguchatai.llamaandroid.data.db.ChatDatabase
import com.reguchatai.llamaandroid.data.db.entity.*
import com.reguchatai.llamaandroid.llm.LlamaCallback
import com.reguchatai.llamaandroid.llm.LlamaManager
import com.reguchatai.llamaandroid.model.ChatConfig
import com.reguchatai.llamaandroid.error.AppError
import com.reguchatai.llamaandroid.util.Result
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import java.util.UUID

class ChatRepository(
    private val database: ChatDatabase,
    private val llamaManager: LlamaManager,
    private val json: Json
) {
    private val chatDao = database.chatDao()
    private val messageDao = database.messageDao()

    private fun getModelPath(): String {
        return "final_model_q8.gguf" // This would come from your asset path
    }
    
    suspend fun initializeModel(): Result<String> {
        return try {
            Log.d(TAG, "Initializing model")
            val initialized = llamaManager.initialize()
            if (initialized) {
                Result.Success(getModelPath())
            } else {
                Result.Error(AppError.ModelError("Model initialization failed"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing model", e)
            Result.Error(AppError.ModelError("Failed to initialize model", e))
        }
    }


    fun getAllChats(): Flow<Result<List<Chat>>> = flow {
        try {
            emit(Result.Loading)
            chatDao.getAllChats()
                .catch { e ->
                    Log.e(TAG, "Error fetching chats", e)
                    emit(Result.Error(AppError.DatabaseError(
                        message = "Failed to load chats",
                        cause = e
                    )))
                }
                .collect { chats ->
                    emit(Result.Success(chats))
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error in getAllChats", e)
            emit(Result.Error(AppError.DatabaseError(
                message = "Failed to load chats",
                cause = e
            )))
        }
    }

    fun getChatWithMessages(chatId: String): Flow<Result<ChatWithMessages>> = flow {
        try {
            Log.d(TAG, "Starting chat observation for $chatId")
            emit(Result.Loading)
            chatDao.getChatWithMessages(chatId)
                .filterNotNull()
                .catch { e ->
                    Log.e(TAG, "Error fetching chat with messages", e)
                    if (e is AppError.DatabaseError) {
                        // Handle the specific database error
                        // You can show an error message or retry the operation
                        emit(Result.Error(e))
                    } else {
                        emit(Result.Error(AppError.DatabaseError(
                            message = "Failed to load chat messages",
                            cause = e
                        )))
                    }
                }
                .collect { chatWithMessages ->
                    emit(Result.Success(chatWithMessages))
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error in getChatWithMessages", e)
            emit(Result.Error(AppError.DatabaseError(
                message = "Failed to load chat messages",
                cause = e
            )))
        }
    }

    suspend fun startConversation(chatId: String): Result<Unit> = try {
        llamaManager.startConversation(chatId)
        Result.Success(Unit)
    } catch (e: Exception) {
        Log.e(TAG, "Error starting conversation", e)
        Result.Error(AppError.ModelError("Failed to start conversation", e))
    }

    suspend fun createNewChat(
        title: String = "New Chat",
        config: ChatConfig? = null
    ): Result<String> = try {
        database.withTransaction {
            val chat = Chat(
                id = UUID.randomUUID().toString(),
                title = title,
                modelConfig = config?.let { json.encodeToString(ChatConfig.serializer(), it) }
            )
            chatDao.insertChat(chat)
            Result.Success(chat.id)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error creating new chat", e)
        Result.Error(AppError.DatabaseError(
            message = "Failed to create new chat",
            cause = e
        ))
    }


   suspend fun processUserMessage(
        chatId: String,
        userMessage: String,
        maxTokens: Int,
        callback: LlamaCallback,
        systemRole: String,
        useDynamicTopK: Boolean = true
    ): Result<Unit> = try {
        // Check that the chat exists.
        database.withTransaction {
            chatDao.getChatById(chatId) ?: throw AppError.DatabaseError("Chat not found")
        }

        // Second transaction: Get config and messages
        val (config, messages) = database.withTransaction {
            val config = chatDao.getChatById(chatId)?.modelConfig?.let {
                json.decodeFromString(ChatConfig.serializer(), it)
            } ?: ChatConfig()
            val messages = messageDao.getMessagesForChat(chatId).first()
            Pair(config, messages)
        }



        // Generate response using the messages already in the database.
        llamaManager.generate(
            chatId = chatId,
            messages = messages,
            temperature = config.temperature,
            topP = config.topP,
            maxTokens = maxTokens,
            callback = callback,
            systemRole = systemRole,
            useDynamicTopK = useDynamicTopK
        )
        
        Result.Success(Unit)
    } catch (e: Exception) {
        Log.e(TAG, "Error processing message", e)
        Result.Error(when (e) {
            is AppError -> e
            else -> AppError.GeneralError("Failed to process message", e)
        })
    }


    suspend fun saveMessage(message: Message): Result<Unit> = try {
        database.withTransaction {
            messageDao.insertMessageIfNotExists(message)
            chatDao.updateLastMessage(message.chatId, message.content, message.timestamp)
            
            if (message.isUserMessage) {
                val messageCount = messageDao.getMessageCount(message.chatId)
                if (messageCount <= 1) {
                    val truncatedMessage = message.content.take(30).let { 
                        if (it.length >= 30) "$it..." else it 
                    }
                    chatDao.updateChatTitleIfDefault(message.chatId, truncatedMessage)
                }
            }
            Result.Success(Unit)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error saving message", e)
        Result.Error(AppError.DatabaseError("Failed to save message", e))
    }


    private suspend fun updateChatTitle(chatId: String, message: String) {
        val chat = chatDao.getChatById(chatId)
        chat?.let {
            val truncatedMessage = message.take(50).let { msg ->
                if (msg.length == 50) "$msg..." else msg
            }
            chatDao.updateChat(it.copy(title = truncatedMessage))
        }
    }        

    
        
    suspend fun saveAssistantResponse(
        chatId: String,
        response: String,
        messageId: String
    ): Result<Unit> = try {
        Log.d(TAG, "Saving assistant response, messageId: $messageId")
        
        database.withTransaction {
            val messageContent = response.trim()
            val timestamp = System.currentTimeMillis()
            // Check for message existence without assigning it to a variable.
            messageDao.getMessageById(messageId) ?: throw AppError.DatabaseError("Message not found: $messageId")
            
            val updated = messageDao.updateMessageSafely(messageId, messageContent, timestamp)
            if (!updated) {
                throw AppError.DatabaseError("Failed to update message: $messageId")
            }

            // Update chat's last message
            chatDao.updateLastMessage(chatId, messageContent, timestamp)
            
            // Verify update
            val verifiedContent = messageDao.verifyMessageContent(messageId)
            if (verifiedContent != messageContent) {
                throw AppError.DatabaseError("Message update verification failed")
            }

            Result.Success(Unit)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error saving assistant response", e)
        Result.Error(AppError.DatabaseError("Failed to save response", e))
    }

    suspend fun getMessagesForChat(chatId: String): Result<List<Message>> = try {
        val messages = messageDao.getMessagesForChat(chatId).first()
        Result.Success(messages)
    } catch (e: Exception) {
        Log.e(TAG, "Error fetching messages for chat", e)
        Result.Error(AppError.DatabaseError("Failed to fetch messages", e))
    }




    suspend fun verifyMessageExists(messageId: String): Boolean {
        return messageDao.verifyMessageExists(messageId)
    }

    suspend fun cleanup(): Result<Unit> = try {
        llamaManager.cleanup()
        Result.Success(Unit)
    } catch (e: Exception) {
        Log.e(TAG, "Error during cleanup", e)
        Result.Error(AppError.ModelError("Failed to cleanup", e))
    }

    suspend fun deleteChat(chatId: String): Result<Unit> = try {
        database.withTransaction {
            chatDao.getChatById(chatId)?.let { chat ->
                messageDao.deleteMessagesForChat(chatId)
                chatDao.deleteChat(chat)
            }
            Result.Success(Unit)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error deleting chat", e)
        Result.Error(AppError.DatabaseError(
            message = "Failed to delete chat",
            cause = e
        ))
    }

    fun stopGeneration() {
        try {
            llamaManager.stopGeneration()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping generation", e)
            // Convert to AppError but don't throw since we're stopping anyway
            AppError.ModelError("Failed to stop generation", e)
        }
    }

    companion object {
        private const val TAG = "ChatRepository"
        private const val DEFAULT_SYSTEM_PROMPT = "You are a helpful and knowledgeable assistant."
    }
}