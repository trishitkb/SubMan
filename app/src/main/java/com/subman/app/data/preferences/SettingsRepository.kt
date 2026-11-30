package com.subman.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val currencyKey = stringPreferencesKey("currency_code")
    private val themeKey = stringPreferencesKey("theme")

    val currencyCode: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[currencyKey] ?: "INR"
    }

    val theme: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[themeKey] ?: "LIGHT"
    }

    suspend fun setCurrencyCode(currencyCode: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[currencyKey] = currencyCode
        }
    }

    suspend fun setTheme(theme: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[themeKey] = theme
        }
    }
}
