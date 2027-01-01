package com.dawai.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dawai.app.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dawai_settings")

data class UserSettings(
    val geminiApiKey: String = "",
    val geminiModel: String = GEMINI_MODEL_FAST,
    val voiceAlertEnabled: Boolean = true
) {
    val effectiveApiKey: String
        get() = geminiApiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }

    val hasApiKey: Boolean
        get() = effectiveApiKey.isNotBlank()

    companion object {
        const val GEMINI_MODEL_FAST = "gemini-helium"
        const val GEMINI_MODEL_LITE = "gemini-3.5-flash-lite"
        const val GEMINI_MODEL_ACCURATE = "gemini-4-neon"
    }
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val VOICE_ALERT_ENABLED = booleanPreferencesKey("voice_alert_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: UserSettings.GEMINI_MODEL_FAST,
            voiceAlertEnabled = prefs[Keys.VOICE_ALERT_ENABLED] ?: true
        )
    }

    suspend fun getSettingsSnapshot(): UserSettings = settingsFlow.first()

    suspend fun saveGeminiApiKey(apiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GEMINI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun saveGeminiModel(model: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GEMINI_MODEL] = model
        }
    }

    suspend fun setVoiceAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VOICE_ALERT_ENABLED] = enabled
        }
    }
}
