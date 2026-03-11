package com.reguchatai.llamaandroid.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

// Single DataStore instance for all app preferences
private val Context.appDataStore by preferencesDataStore(
    name = "app_preferences"
)

object DataStoreUtils {
    fun getDataStore(context: Context): DataStore<Preferences> = context.appDataStore
}