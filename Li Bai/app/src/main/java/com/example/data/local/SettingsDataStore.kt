package com.example.data.local

import android.content.Context
import androidx.annotation.Keep
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "li_bai_settings")

@Keep
data class UserPreferences(
    val toneColorsEnabled: Boolean = true,
    val showTraditional: Boolean = true,
    val showPinyinOnCardFront: Boolean = false,
    val darkThemeEnabled: Boolean = false,
    val speechRate: Float = 1.0f
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val TONE_COLORS = booleanPreferencesKey("tone_colors_enabled")
        val SHOW_TRADITIONAL = booleanPreferencesKey("show_traditional")
        val SHOW_PINYIN_FRONT = booleanPreferencesKey("show_pinyin_on_card_front")
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            toneColorsEnabled = prefs[Keys.TONE_COLORS] ?: true,
            showTraditional = prefs[Keys.SHOW_TRADITIONAL] ?: true,
            showPinyinOnCardFront = prefs[Keys.SHOW_PINYIN_FRONT] ?: false,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: false,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f
        )
    }

    suspend fun setToneColorsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TONE_COLORS] = enabled }
    }

    suspend fun setShowTraditional(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TRADITIONAL] = enabled }
    }

    suspend fun setShowPinyinOnCardFront(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PINYIN_FRONT] = enabled }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate }
    }
}
