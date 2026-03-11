package com.reguchatai.llamaandroid.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ConsentManager(private val context: Context) {
    private val dataStore = DataStoreUtils.getDataStore(context)
    private val consentKey = booleanPreferencesKey("terms_consent")
    
    val hasConsented: Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[consentKey] ?: false
        }

    suspend fun setConsent(accepted: Boolean) {
        dataStore.edit { preferences ->
            preferences[consentKey] = accepted
        }
    }
}