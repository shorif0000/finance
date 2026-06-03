package com.example.data.pref

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dainik_express_settings")

class SettingsManager(private val context: Context) {
    companion object {
        val KEY_THEME = stringPreferencesKey("theme_mode") // "SYSTEM", "LIGHT", "DARK"
        val KEY_AUTO_BACKUP = booleanPreferencesKey("auto_backup")
        val KEY_NOTIFY_EXPENSE = booleanPreferencesKey("notify_expense")
        val KEY_NOTIFY_SAVINGS = booleanPreferencesKey("notify_savings")
        val KEY_NOTIFY_DEBT = booleanPreferencesKey("notify_debt")
        val KEY_LAST_SYNC = longPreferencesKey("last_sync_timestamp")
    }

    val themeMode: Flow<String> = context.dataStore.data.map { pref ->
        pref[KEY_THEME] ?: "SYSTEM"
    }

    val autoBackup: Flow<Boolean> = context.dataStore.data.map { pref ->
        pref[KEY_AUTO_BACKUP] ?: true
    }

    val notifyExpense: Flow<Boolean> = context.dataStore.data.map { pref ->
        pref[KEY_NOTIFY_EXPENSE] ?: true
    }

    val notifySavings: Flow<Boolean> = context.dataStore.data.map { pref ->
        pref[KEY_NOTIFY_SAVINGS] ?: true
    }

    val notifyDebt: Flow<Boolean> = context.dataStore.data.map { pref ->
        pref[KEY_NOTIFY_DEBT] ?: true
    }

    val lastSyncTime: Flow<Long> = context.dataStore.data.map { pref ->
        pref[KEY_LAST_SYNC] ?: 0L
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { pref ->
            pref[KEY_THEME] = mode
        }
    }

    suspend fun setAutoBackup(enabled: Boolean) {
        context.dataStore.edit { pref ->
            pref[KEY_AUTO_BACKUP] = enabled
        }
    }

    suspend fun setNotifyExpense(enabled: Boolean) {
        context.dataStore.edit { pref ->
            pref[KEY_NOTIFY_EXPENSE] = enabled
        }
    }

    suspend fun setNotifySavings(enabled: Boolean) {
        context.dataStore.edit { pref ->
            pref[KEY_NOTIFY_SAVINGS] = enabled
        }
    }

    suspend fun setNotifyDebt(enabled: Boolean) {
        context.dataStore.edit { pref ->
            pref[KEY_NOTIFY_DEBT] = enabled
        }
    }

    suspend fun setLastSyncTime(time: Long) {
        context.dataStore.edit { pref ->
            pref[KEY_LAST_SYNC] = time
        }
    }
}
