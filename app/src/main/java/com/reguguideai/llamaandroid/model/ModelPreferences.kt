package com.reguchatai.llamaandroid.model

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import androidx.datastore.preferences.core.emptyPreferences

private val Context.dataStore by preferencesDataStore(name = "model_preferences")

class ModelPreferences(private val context: Context) {
    
    val modelPath: Flow<String?> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading preferences", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[CURRENT_MODEL_PATH]
        }

    val lastUpdateTime: Flow<Long?> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading preferences", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[LAST_UPDATE_TIME]
        }

    suspend fun setModelPath(path: String) {
        try {
            context.dataStore.edit { preferences ->
                preferences[CURRENT_MODEL_PATH] = path
                preferences[LAST_UPDATE_TIME] = System.currentTimeMillis()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting model path", e)
        }
    }

    suspend fun clearModelPath() {
        try {
            context.dataStore.edit { preferences ->
                preferences.remove(CURRENT_MODEL_PATH)
                preferences.remove(LAST_UPDATE_TIME)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing model path", e)
        }
    }

    suspend fun setModelConfig(config: Map<String, String>) {
        try {
            context.dataStore.edit { preferences ->
                preferences[MODEL_CONFIG] = config.entries.joinToString(",") { 
                    "${it.key}=${it.value}" 
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting model config", e)
        }
    }

    val modelConfig: Flow<Map<String, String>> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error reading preferences", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[MODEL_CONFIG]?.split(",")
                ?.map { it.split("=") }
                ?.filter { it.size == 2 }
                ?.associate { it[0] to it[1] }
                ?: emptyMap()
        }

    suspend fun clearModelConfig() {
        try {
            context.dataStore.edit { preferences ->
                preferences.remove(MODEL_CONFIG)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing model config", e)
        }
    }

    companion object {
        private const val TAG = "ModelPreferences"
        private val CURRENT_MODEL_PATH = stringPreferencesKey("current_model_path")
        private val LAST_UPDATE_TIME = longPreferencesKey("last_update_time")
        private val MODEL_CONFIG = stringPreferencesKey("model_config")
    }
}