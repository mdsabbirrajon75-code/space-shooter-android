package com.example.spaceshooter.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "space_shooter_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VISUAL_QUALITY = stringPreferencesKey("visual_quality")
        val SCREEN_EFFECTS = booleanPreferencesKey("screen_effects")
        val TOUCH_SENSITIVITY = floatPreferencesKey("touch_sensitivity")
        val HAPTICS = booleanPreferencesKey("haptics")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        val qualityName = prefs[Keys.VISUAL_QUALITY] ?: VisualQuality.HIGH.name
        val quality = runCatching { VisualQuality.valueOf(qualityName) }.getOrDefault(VisualQuality.HIGH)
        GameSettings(
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.65f).coerceIn(0f, 1f),
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            visualQuality = quality,
            screenEffectsEnabled = prefs[Keys.SCREEN_EFFECTS] ?: true,
            touchSensitivity = (prefs[Keys.TOUCH_SENSITIVITY] ?: 1.15f).coerceIn(0.6f, 2.0f),
            hapticFeedbackEnabled = prefs[Keys.HAPTICS] ?: true
        )
    }

    suspend fun updateMusicVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun updateSfxVolume(volume: Float) {
        context.settingsDataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun updateVisualQuality(quality: VisualQuality) {
        context.settingsDataStore.edit { it[Keys.VISUAL_QUALITY] = quality.name }
    }

    suspend fun updateScreenEffects(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SCREEN_EFFECTS] = enabled }
    }

    suspend fun updateTouchSensitivity(sensitivity: Float) {
        context.settingsDataStore.edit { it[Keys.TOUCH_SENSITIVITY] = sensitivity.coerceIn(0.6f, 2.0f) }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS] = enabled }
    }
}
