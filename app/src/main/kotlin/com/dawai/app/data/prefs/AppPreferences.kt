package com.dawai.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
    val voiceAlertEnabled: Boolean = true,
    val lastSeenVersionCode: Int = 0
) {
    val effectiveApiKey: String
        get() = AppPreferences.sanitizeApiKey(geminiApiKey).ifBlank {
            AppPreferences.sanitizeApiKey(BuildConfig.GEMINI_API_KEY)
        }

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
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: UserSettings.GEMINI_MODEL_FAST,
            voiceAlertEnabled = prefs[Keys.VOICE_ALERT_ENABLED] ?: true,
            lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0
        )
    }

    suspend fun getSettingsSnapshot(): UserSettings = settingsFlow.first()

    suspend fun saveGeminiApiKey(apiKey: String) {
        val cleaned = sanitizeApiKey(apiKey)
        context.dataStore.edit { prefs ->
            prefs[Keys.GEMINI_API_KEY] = cleaned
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

    suspend fun saveLastSeenVersionCode(versionCode: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_VERSION_CODE] = versionCode
        }
    }

    companion object {
        private val INVISIBLE_AND_QUOTES_RE =
            Regex("[\\s\"'\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u2069\\uFEFF\\u00A0]")

        fun sanitizeApiKey(raw: String): String =
            raw.replace(INVISIBLE_AND_QUOTES_RE, "")
    }
}
