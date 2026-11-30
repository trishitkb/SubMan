package com.subman.app.data.preferences

import android.content.Context
import com.subman.app.data.AppSettingsBackup
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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
    private val monthlyLimitMinorUnitsKey = longPreferencesKey("monthly_limit_minor_units")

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

    val monthlyLimitMinorUnits: Flow<Long?> = context.settingsDataStore.data.map { preferences ->
        preferences[monthlyLimitMinorUnitsKey]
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

    suspend fun setMonthlyLimitMinorUnits(limitMinorUnits: Long?) {
        context.settingsDataStore.edit { preferences ->
            if (limitMinorUnits == null) {
                preferences.remove(monthlyLimitMinorUnitsKey)
            } else {
                preferences[monthlyLimitMinorUnitsKey] = limitMinorUnits
            }
        }
    }

    suspend fun backupSettings(): AppSettingsBackup {
        val preferences = context.settingsDataStore.data.first()
        return AppSettingsBackup(
            currencyCode = preferences[currencyKey] ?: "INR",
            theme = preferences[themeKey] ?: "LIGHT",
            remindersEnabled = preferences[remindersEnabledKey] ?: false,
            defaultReminderDays = preferences[defaultReminderDaysKey] ?: 3,
            defaultReminderHour = preferences[defaultReminderHourKey] ?: 9,
            defaultReminderMinute = preferences[defaultReminderMinuteKey] ?: 0,
            defaultRepeatDaily = preferences[defaultRepeatDailyKey] ?: false,
            monthlyLimitMinorUnits = preferences[monthlyLimitMinorUnitsKey],
        )
    }

    suspend fun restoreSettings(settings: AppSettingsBackup) {
        context.settingsDataStore.edit { preferences ->
            preferences[currencyKey] = settings.currencyCode
            preferences[themeKey] = settings.theme
            preferences[remindersEnabledKey] = settings.remindersEnabled
            preferences[defaultReminderDaysKey] = settings.defaultReminderDays
            preferences[defaultReminderHourKey] = settings.defaultReminderHour
            preferences[defaultReminderMinuteKey] = settings.defaultReminderMinute
            preferences[defaultRepeatDailyKey] = settings.defaultRepeatDaily
            if (settings.monthlyLimitMinorUnits == null) {
                preferences.remove(monthlyLimitMinorUnitsKey)
            } else {
                preferences[monthlyLimitMinorUnitsKey] = settings.monthlyLimitMinorUnits
            }
        }
    }
}
