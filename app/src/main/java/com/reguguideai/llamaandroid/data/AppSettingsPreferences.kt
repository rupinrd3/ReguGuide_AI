package com.reguchatai.llamaandroid.data

import android.content.Context
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AppSettingsPreferences(private val context: Context) {
    private val dataStore = DataStoreUtils.getDataStore(context)
    
    // Define preference keys
    private object PreferenceKeys {
        val THEME_KEY = booleanPreferencesKey("theme_dark_mode")
        val CHAT_HISTORY_KEY = booleanPreferencesKey("save_chat_history")
    }

    val isDarkMode: Flow<Boolean> = dataStore.data
        .map { preferences -> 
            preferences[PreferenceKeys.THEME_KEY] ?: false 
        }

    val saveChatHistory: Flow<Boolean> = dataStore.data
        .map { preferences -> 
            preferences[PreferenceKeys.CHAT_HISTORY_KEY] ?: true 
        }

    suspend fun updateDarkMode(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.THEME_KEY] = enabled
        }
    }

    suspend fun updateSaveChatHistory(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.CHAT_HISTORY_KEY] = enabled
        }
    }
}