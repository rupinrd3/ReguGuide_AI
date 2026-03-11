package com.reguchatai.llamaandroid.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AppPreferences(private val context: Context) {
    private val firstLaunchKey = booleanPreferencesKey("first_launch")
    private val dataStore = DataStoreUtils.getDataStore(context)

    val isFirstLaunch: Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[firstLaunchKey] ?: true
        }

    suspend fun setFirstLaunchComplete() {
        dataStore.edit { preferences ->
            preferences[firstLaunchKey] = false
        }
    }
}