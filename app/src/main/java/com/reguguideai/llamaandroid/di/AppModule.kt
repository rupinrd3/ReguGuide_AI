package com.reguchatai.llamaandroid.di

import android.app.Application
import com.reguchatai.llamaandroid.data.db.ChatDatabase
import com.reguchatai.llamaandroid.llm.LlamaManager
import com.reguchatai.llamaandroid.data.repository.ChatRepository
import kotlinx.serialization.json.Json
import javax.inject.Singleton
import com.reguchatai.llamaandroid.llm.model.BuildType
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.llm.ModelProviderFactory

class AppModule(private val application: Application) {
    @Singleton
    fun provideChatDatabase(): ChatDatabase {
        return ChatDatabase.getDatabase(application)
    }

    @Singleton
    fun provideLlamaManager(): LlamaManager {
        val provider = ModelProviderFactory(application).createProvider(
            if (ModelConfig.DEV_MODE) BuildType.DEBUG else BuildType.RELEASE
        )
        return LlamaManager(application, provider)
    }

    @Singleton
    fun provideChatRepository(
        database: ChatDatabase,
        llamaManager: LlamaManager
    ): ChatRepository {
        return ChatRepository(
            database = database,
            llamaManager = llamaManager,
            json = Json {
                ignoreUnknownKeys = true
                prettyPrint = true
            }
        )
    }

    @Singleton
    fun provideJson(): Json {
        return Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        }
    }
}