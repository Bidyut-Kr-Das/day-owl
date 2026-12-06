package com.example.dayowl.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class DataStoreManager(private val context: Context) {

    companion object {
        val USERNAME_KEY = stringPreferencesKey("username")
        val KEEP_AWAKE_KEY = booleanPreferencesKey("keep_screen_awake")
    }

    /** On by default: the host's low-latency Wi-Fi lock only holds while the screen is on. */
    val keepScreenAwakeFlow: Flow<Boolean> = context.dataStore.data.map { it[KEEP_AWAKE_KEY] ?: true }

    suspend fun saveKeepScreenAwake(enabled: Boolean) {
        context.dataStore.edit { it[KEEP_AWAKE_KEY] = enabled }
    }

    val usernameFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[USERNAME_KEY] ?: "User_${(100..999).random()}"
    }

    suspend fun saveUsername(username: String) {
        context.dataStore.edit { preferences ->
            preferences[USERNAME_KEY] = username
        }
    }
}
