package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.readerDataStore by preferencesDataStore(name = "reader_preferences")

enum class HighlightTheme(val key: String) {
    SAPPHIRE("sapphire"),
    AMBER("amber"),
    EMERALD("emerald");

    companion object {
        fun fromKey(key: String?): HighlightTheme =
            entries.firstOrNull { it.key == key } ?: SAPPHIRE
    }
}

enum class AmbientMode(val key: String) {
    BLUE_FLAME("blue_flame"),
    RAIN("rain"),
    OFF("off");

    companion object {
        fun fromKey(key: String?): AmbientMode =
            entries.firstOrNull { it.key == key } ?: BLUE_FLAME
    }
}

data class ReaderPreferences(
    val fontSizeSp: Float = 19f,
    val lineSpacingMultiplier: Float = 1.65f,
    val playbackSpeed: Float = 1.0f,
    val highlightTheme: HighlightTheme = HighlightTheme.SAPPHIRE,
    val ambientMode: AmbientMode = AmbientMode.BLUE_FLAME,
    val ambientSoundEnabled: Boolean = true
)

class ReaderPreferencesStore(private val context: Context) {
    private object Keys {
        val FONT_SIZE = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing_multiplier")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val HIGHLIGHT_THEME = stringPreferencesKey("highlight_theme")
        val AMBIENT_MODE = stringPreferencesKey("ambient_mode")
        val AMBIENT_SOUND = booleanPreferencesKey("ambient_sound_enabled")
    }

    val preferences: Flow<ReaderPreferences> = context.readerDataStore.data.map { prefs ->
        ReaderPreferences(
            fontSizeSp = (prefs[Keys.FONT_SIZE] ?: 19f).coerceIn(15f, 28f),
            lineSpacingMultiplier = (prefs[Keys.LINE_SPACING] ?: 1.65f).coerceIn(1.3f, 2.0f),
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.75f, 2.0f),
            highlightTheme = HighlightTheme.fromKey(prefs[Keys.HIGHLIGHT_THEME]),
            ambientMode = AmbientMode.fromKey(prefs[Keys.AMBIENT_MODE]),
            ambientSoundEnabled = prefs[Keys.AMBIENT_SOUND] ?: true
        )
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.readerDataStore.edit { it[Keys.FONT_SIZE] = sizeSp.coerceIn(15f, 28f) }
    }

    suspend fun setLineSpacing(multiplier: Float) {
        context.readerDataStore.edit { it[Keys.LINE_SPACING] = multiplier.coerceIn(1.3f, 2.0f) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.readerDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.75f, 2.0f) }
    }

    suspend fun setHighlightTheme(theme: HighlightTheme) {
        context.readerDataStore.edit { it[Keys.HIGHLIGHT_THEME] = theme.key }
    }

    suspend fun setAmbientMode(mode: AmbientMode) {
        context.readerDataStore.edit { it[Keys.AMBIENT_MODE] = mode.key }
    }

    suspend fun setAmbientSoundEnabled(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.AMBIENT_SOUND] = enabled }
    }
}
