package com.subman.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val currencyKey = stringPreferencesKey("currency_code")
    private val themeKey = stringPreferencesKey("theme")
    private val remindersEnabledKey = booleanPreferencesKey("reminders_enabled")
    private val defaultReminderDaysKey = intPreferencesKey("default_reminder_days")
    private val defaultReminderHourKey = intPreferencesKey("default_reminder_hour")
    private val defaultReminderMinuteKey = intPreferencesKey("default_reminder_minute")
    private val defaultRepeatDailyKey = booleanPreferencesKey("default_repeat_daily")

    val currencyCode: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[currencyKey] ?: "INR"
    }

    val theme: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[themeKey] ?: "LIGHT"
    }

    val remindersEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[remindersEnabledKey] ?: false
    }

    val defaultReminderDays: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[defaultReminderDaysKey] ?: 3
    }

    val defaultReminderHour: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[defaultReminderHourKey] ?: 9
    }

    val defaultReminderMinute: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[defaultReminderMinuteKey] ?: 0
    }

    val defaultRepeatDaily: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[defaultRepeatDailyKey] ?: false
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

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[remindersEnabledKey] = enabled
        }
    }

    suspend fun setDefaultReminderDays(days: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[defaultReminderDaysKey] = days
        }
    }

    suspend fun setDefaultReminderTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[defaultReminderHourKey] = hour
            preferences[defaultReminderMinuteKey] = minute
        }
    }

    suspend fun setDefaultRepeatDaily(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[defaultRepeatDailyKey] = enabled
        }
    }
}
