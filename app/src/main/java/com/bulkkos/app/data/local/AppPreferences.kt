package com.bulkkos.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bulkkos_prefs")

class AppPreferences(private val context: Context) {

    companion object {
        val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        val KEY_REST_SECONDS = intPreferencesKey("rest_seconds")
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DARK_MODE] ?: true // Default dark mode ramah mata malam hari di kosan
    }

    val restSecondsFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_REST_SECONDS] ?: 90
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DARK_MODE] = enabled }
    }

    suspend fun setRestSeconds(seconds: Int) {
        context.dataStore.edit { it[KEY_REST_SECONDS] = seconds }
    }
}
