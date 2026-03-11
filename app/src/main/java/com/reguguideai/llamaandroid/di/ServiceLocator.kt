package com.reguchatai.llamaandroid.di

import android.app.Application
import com.reguchatai.llamaandroid.data.repository.ChatRepository

object ServiceLocator {
    @Volatile
    private var chatRepository: ChatRepository? = null
    
    fun provideChatRepository(application: Application): ChatRepository {
        synchronized(this) {
            return chatRepository ?: createChatRepository(application)
        }
    }
    
    private fun createChatRepository(application: Application): ChatRepository {
        val appModule = AppModule(application)
        val newRepo = appModule.provideChatRepository(
            appModule.provideChatDatabase(),
            appModule.provideLlamaManager()
        )
        chatRepository = newRepo
        return newRepo
    }

    fun cleanup() {
        chatRepository = null
    }
}