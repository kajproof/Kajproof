package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kajproof_settings"
)

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val BOSS_NAME = stringPreferencesKey("boss_name")
        val BOSS_PHONE = stringPreferencesKey("boss_phone")
        val MANAGER_PIN = stringPreferencesKey("manager_pin")
        val WORKER_NAME = stringPreferencesKey("worker_name")
        val WORKER_ID = stringPreferencesKey("worker_id")
        val LANGUAGE = stringPreferencesKey("language")
        val WHATSAPP_PREF = stringPreferencesKey("whatsapp_pref")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            bossName = prefs[Keys.BOSS_NAME]?.ifBlank { null } ?: DEFAULT_BOSS_NAME,
            bossPhone = prefs[Keys.BOSS_PHONE]?.ifBlank { null } ?: DEFAULT_BOSS_PHONE,
            managerPin = prefs[Keys.MANAGER_PIN] ?: DEFAULT_MANAGER_PIN,
            workerName = prefs[Keys.WORKER_NAME].orEmpty(),
            workerId = prefs[Keys.WORKER_ID].orEmpty(),
            language = prefs[Keys.LANGUAGE]?.let {
                runCatching { AppLanguage.valueOf(it) }.getOrNull()
            } ?: AppLanguage.BANGLA,
            whatsAppPreference = prefs[Keys.WHATSAPP_PREF]?.let {
                runCatching { WhatsAppPreference.valueOf(it) }.getOrNull()
            } ?: WhatsAppPreference.AUTO
        )
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BOSS_NAME] = settings.bossName.trim()
            prefs[Keys.BOSS_PHONE] = settings.bossPhone.trim()
            prefs[Keys.MANAGER_PIN] = settings.managerPin.trim()
            prefs[Keys.WORKER_NAME] = settings.workerName.trim()
            prefs[Keys.WORKER_ID] = settings.workerId.trim()
            prefs[Keys.LANGUAGE] = settings.language.name
            prefs[Keys.WHATSAPP_PREF] = settings.whatsAppPreference.name
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.name
        }
    }

    suspend fun updateWorkerName(workerName: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.WORKER_NAME] = workerName.trim()
        }
    }
}
