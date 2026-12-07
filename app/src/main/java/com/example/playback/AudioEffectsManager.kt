package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import com.example.data.model.EqualizerPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AudioEffectsState(
    val isAvailable: Boolean = false,
    val numberOfBands: Int = 5,
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500,
    val bandCenterFreqHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val bandLevelsMb: List<Short> = listOf(0, 0, 0, 0, 0),
    val activePreset: EqualizerPreset? = EqualizerPreset.FLAT,
    val bassBoostStrength: Int = 0
)

class AudioEffectsManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var boundSessionId: Int = 0

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == boundSessionId) return
        release()
        boundSessionId = audioSessionId
        try {
            val eq = Equalizer(0, audioSessionId).apply { enabled = true }
            val bands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minLv = range.getOrNull(0) ?: -1500
            val maxLv = range.getOrNull(1) ?: 1500
            val freqs = (0 until bands).map { band -> eq.getCenterFreq(band.toShort()) / 1000 }
            val currentLevels = (0 until bands).map { band -> eq.getBandLevel(band.toShort()) }
            equalizer = eq

            val bass = try {
                BassBoost(0, audioSessionId).apply { enabled = true }
            } catch (_: Exception) {
                null
            }
            bassBoost = bass

            _state.update {
                it.copy(
                    isAvailable = true,
                    numberOfBands = bands,
                    minLevelMb = minLv,
                    maxLevelMb = maxLv,
                    bandCenterFreqHz = freqs,
                    bandLevelsMb = currentLevels
                )
            }

            // Re-apply last chosen preset and bass strength
            _state.value.activePreset?.let { applyPreset(it) }
            setBassBoost(_state.value.bassBoostStrength)
        } catch (_: Exception) {
            _state.update { it.copy(isAvailable = false) }
        }
    }

    fun applyPreset(preset: EqualizerPreset) {
        val bands = _state.value.numberOfBands
        val minLv = _state.value.minLevelMb.toInt()
        val maxLv = _state.value.maxLevelMb.toInt()
        val targetLevels = (0 until bands).map { index ->
            val raw = preset.bandLevelsMb.getOrElse(index) { 0 }.toInt()
            raw.coerceIn(minLv, maxLv).toShort()
        }
        try {
            equalizer?.let { eq ->
                targetLevels.forEachIndexed { idx, level ->
                    eq.setBandLevel(idx.toShort(), level)
                }
            }
        } catch (_: Exception) {
        }
        _state.update { it.copy(activePreset = preset, bandLevelsMb = targetLevels) }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Short) {
        val current = _state.value
        val clamped = levelMb.toInt().coerceIn(current.minLevelMb.toInt(), current.maxLevelMb.toInt()).toShort()
        try {
            equalizer?.setBandLevel(bandIndex.toShort(), clamped)
        } catch (_: Exception) {
        }
        val updated = current.bandLevelsMb.toMutableList()
        if (bandIndex in updated.indices) {
            updated[bandIndex] = clamped
        }
        _state.update { it.copy(activePreset = null, bandLevelsMb = updated) }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        try {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength(clamped.toShort())
                }
            }
        } catch (_: Exception) {
        }
        _state.update { it.copy(bassBoostStrength = clamped) }
    }

    fun release() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
        boundSessionId = 0
    }
}
