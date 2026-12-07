package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AspectRatioMode
import com.example.data.model.EqualizerPreset
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mediax_prefs")

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.CORAL_STUDIO,
    val defaultPlaybackSpeed: Float = 1.0f,
    val defaultAspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val swipeGesturesEnabled: Boolean = true,
    val doubleTapSeekSeconds: Int = 10,
    val softwareDecoderFallback: Boolean = true,
    val equalizerPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val bassBoostStrength: Int = 0,
    val vaultPin: String = ""
)

class MediaXPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val DEFAULT_ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val SWIPE_GESTURES = booleanPreferencesKey("swipe_gestures")
        val DOUBLE_TAP_SEEK = intPreferencesKey("double_tap_seek")
        val SOFTWARE_DECODER_FALLBACK = booleanPreferencesKey("software_decoder_fallback")
        val EQUALIZER_PRESET = stringPreferencesKey("equalizer_preset")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VAULT_PIN = stringPreferencesKey("vault_pin")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.DARK,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { name ->
                AccentPreset.entries.firstOrNull { it.name == name }
            } ?: AccentPreset.CORAL_STUDIO,
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT_RATIO]?.let { name ->
                AspectRatioMode.entries.firstOrNull { it.name == name }
            } ?: AspectRatioMode.FIT,
            swipeGesturesEnabled = prefs[Keys.SWIPE_GESTURES] ?: true,
            doubleTapSeekSeconds = prefs[Keys.DOUBLE_TAP_SEEK] ?: 10,
            softwareDecoderFallback = prefs[Keys.SOFTWARE_DECODER_FALLBACK] ?: true,
            equalizerPreset = prefs[Keys.EQUALIZER_PRESET]?.let { name ->
                EqualizerPreset.entries.firstOrNull { it.name == name }
            } ?: EqualizerPreset.FLAT,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            vaultPin = prefs[Keys.VAULT_PIN] ?: ""
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setDefaultAspectRatio(mode: AspectRatioMode) {
        context.dataStore.edit { it[Keys.DEFAULT_ASPECT_RATIO] = mode.name }
    }

    suspend fun setSwipeGesturesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SWIPE_GESTURES] = enabled }
    }

    suspend fun setDoubleTapSeekSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.DOUBLE_TAP_SEEK] = seconds }
    }

    suspend fun setSoftwareDecoderFallback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOFTWARE_DECODER_FALLBACK] = enabled }
    }

    suspend fun setEqualizerPreset(preset: EqualizerPreset) {
        context.dataStore.edit { it[Keys.EQUALIZER_PRESET] = preset.name }
    }

    suspend fun setBassBoostStrength(strength: Int) {
        context.dataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    }

    suspend fun setVaultPin(pin: String) {
        context.dataStore.edit { it[Keys.VAULT_PIN] = pin }
    }
}
