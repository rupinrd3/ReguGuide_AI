package com.reguchatai.llamaandroid.settings

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.*
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.data.DataStoreUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class SettingsManager(private val context: Context) {
    private object PreferencesKeys {
        val TEMPERATURE = floatPreferencesKey("temperature")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
        val TOP_P = floatPreferencesKey("top_p")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SAVE_CHAT_HISTORY = booleanPreferencesKey("save_chat_history")
        val USE_VULKAN = booleanPreferencesKey("use_vulkan")
        val SYSTEM_ROLE = stringPreferencesKey("system_role")
        val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        val USE_DYNAMIC_TOP_K = booleanPreferencesKey("use_dynamic_top_k")  // New key
        val STATIC_TOP_K_VALUE = intPreferencesKey("static_top_k_value")  // New key
    }

    private val dataStore = DataStoreUtils.getDataStore(context)

    // Change context.settingsDataStore to dataStore
    val settings: Flow<LlamaSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading preferences", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            LlamaSettings(
                temperature = preferences[PreferencesKeys.TEMPERATURE] ?: ModelConfig.DEFAULT_TEMPERATURE,
                maxTokens = preferences[PreferencesKeys.MAX_TOKENS] ?: ModelConfig.MAX_RESPONSE_TOKENS,
                topP = preferences[PreferencesKeys.TOP_P] ?: ModelConfig.DEFAULT_TOP_P,
                isDarkMode = preferences[PreferencesKeys.DARK_MODE] ?: false,
                saveChatHistory = preferences[PreferencesKeys.SAVE_CHAT_HISTORY] ?: true,
                useVulkan = preferences[PreferencesKeys.USE_VULKAN] ?: true,
                systemRole = preferences[PreferencesKeys.SYSTEM_ROLE] ?: LlamaSettings.DEFAULT_SYSTEM_ROLE,
                isFirstLaunch = preferences[PreferencesKeys.FIRST_LAUNCH] ?: true,
                useDynamicTopK = preferences[PreferencesKeys.USE_DYNAMIC_TOP_K] ?: false,  
                staticTopKValue = preferences[PreferencesKeys.STATIC_TOP_K_VALUE] ?: 50  
            )
        }

    suspend fun updateSettings(event: SettingsEvent) {
        try {
            when (event) {
                is SettingsEvent.UpdateTemperature -> 
                    updateSetting(PreferencesKeys.TEMPERATURE, event.value)
                is SettingsEvent.UpdateMaxTokens -> 
                    updateSetting(PreferencesKeys.MAX_TOKENS, event.value)
                is SettingsEvent.UpdateTopP -> 
                    updateSetting(PreferencesKeys.TOP_P, event.value)
                is SettingsEvent.UpdateDarkMode -> 
                    updateSetting(PreferencesKeys.DARK_MODE, event.enabled)
                is SettingsEvent.UpdateSaveChatHistory -> 
                    updateSetting(PreferencesKeys.SAVE_CHAT_HISTORY, event.enabled)
                is SettingsEvent.UpdateUseVulkan -> 
                    updateSetting(PreferencesKeys.USE_VULKAN, event.enabled)
                is SettingsEvent.UpdateSystemRole -> 
                    updateSetting(PreferencesKeys.SYSTEM_ROLE, event.role)
                is SettingsEvent.UpdateFirstLaunch -> 
                    updateSetting(PreferencesKeys.FIRST_LAUNCH, event.completed)
                is SettingsEvent.UpdateUseDynamicTopK ->  // New handler
                    updateSetting(PreferencesKeys.USE_DYNAMIC_TOP_K, event.enabled)
                is SettingsEvent.UpdateStaticTopKValue ->  // New handler
                    updateSetting(PreferencesKeys.STATIC_TOP_K_VALUE, event.value)
                is SettingsEvent.ResetToDefaults -> resetToDefaults()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating settings", e)
            throw e
        }
    }

    private suspend fun <T> updateSetting(key: Preferences.Key<T>, value: T) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    suspend fun resetToDefaults() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    companion object {
        private const val TAG = "SettingsManager"
    }
}