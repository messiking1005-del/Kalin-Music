package com.kalin.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioFxState(
    val enabled: Boolean = true,
    val activePresetId: String = "flat",
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0, // 0..1000
    val loudnessGainMb: Int = 0, // 0..1500
    val reverbPreset: Int = 0, // 0..5
    val bandRangeMinMb: Int = -1500,
    val bandRangeMaxMb: Int = 1500,
    val bandLabels: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz"),
    val hardwareAttached: Boolean = false,
)

/**
 * Wraps real Android platform AudioEffect DSP (Equalizer, BassBoost, LoudnessEnhancer,
 * PresetReverb) attached to ExoPlayer's active audio session ID.
 */
class AudioFxEngine {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var presetReverb: PresetReverb? = null
    private var currentSessionId: Int = 0

    private val _state = MutableStateFlow(AudioFxState())
    val state: StateFlow<AudioFxState> = _state.asStateFlow()

    val reverbNames = listOf(
        "Desactivado",
        "Cuarto pequeño",
        "Sala mediana",
        "Sala grande",
        "Auditorio",
        "Estudio (Plate)",
    )

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == currentSessionId) return
        releaseEffects()
        currentSessionId = audioSessionId
        var attached = false

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val range = eq.bandLevelRange
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val labels = (0 until minOf(5, numBands)).map { band ->
                val hz = eq.getCenterFreq(band.toShort()) / 1000
                if (hz >= 1000) "${"%.1f".format(hz / 1000f).removeSuffix(".0")}kHz" else "${hz}Hz"
            }
            equalizer = eq
            _state.value = _state.value.copy(
                bandRangeMinMb = range.getOrNull(0)?.toInt() ?: -1500,
                bandRangeMaxMb = range.getOrNull(1)?.toInt() ?: 1500,
                bandLabels = if (labels.size == 5) labels else _state.value.bandLabels,
            )
            attached = true
        }

        runCatching {
            bassBoost = BassBoost(0, audioSessionId)
            attached = true
        }

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
            attached = true
        }

        runCatching {
            presetReverb = PresetReverb(0, audioSessionId)
            attached = true
        }

        _state.value = _state.value.copy(hardwareAttached = attached)
        applyAll(_state.value)
    }

    fun updateState(
        enabled: Boolean = _state.value.enabled,
        presetId: String = _state.value.activePresetId,
        bandLevelsMb: List<Int> = _state.value.bandLevelsMb,
        bassBoostStrength: Int = _state.value.bassBoostStrength,
        loudnessGainMb: Int = _state.value.loudnessGainMb,
        reverbPreset: Int = _state.value.reverbPreset,
    ) {
        val next = _state.value.copy(
            enabled = enabled,
            activePresetId = presetId,
            bandLevelsMb = bandLevelsMb.map { it.coerceIn(_state.value.bandRangeMinMb, _state.value.bandRangeMaxMb) },
            bassBoostStrength = bassBoostStrength.coerceIn(0, 1000),
            loudnessGainMb = loudnessGainMb.coerceIn(0, 1500),
            reverbPreset = reverbPreset.coerceIn(0, 5),
        )
        _state.value = next
        applyAll(next)
    }

    private fun applyAll(st: AudioFxState) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = st.enabled
                val count = eq.numberOfBands.toInt()
                for (i in 0 until minOf(count, st.bandLevelsMb.size)) {
                    val level = st.bandLevelsMb[i]
                        .coerceIn(eq.bandLevelRange[0].toInt(), eq.bandLevelRange[1].toInt())
                    eq.setBandLevel(i.toShort(), level.toShort())
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = st.enabled && st.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(st.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
        runCatching {
            loudnessEnhancer?.let { le ->
                le.enabled = st.enabled && st.loudnessGainMb > 0
                le.setTargetGain(st.loudnessGainMb.coerceIn(0, 1500))
            }
        }
        runCatching {
            presetReverb?.let { pr ->
                val nativePreset = when (st.reverbPreset) {
                    1 -> PresetReverb.PRESET_SMALLROOM
                    2 -> PresetReverb.PRESET_MEDIUMROOM
                    3 -> PresetReverb.PRESET_LARGEROOM
                    4 -> PresetReverb.PRESET_MEDIUMHALL
                    5 -> PresetReverb.PRESET_PLATE
                    else -> PresetReverb.PRESET_NONE
                }
                pr.enabled = st.enabled && st.reverbPreset > 0
                pr.preset = nativePreset
            }
        }
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        presetReverb = null
    }

    fun release() {
        releaseEffects()
        currentSessionId = 0
    }
}
