package com.kalin.music.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kalin.music.data.db.AppVisualStyle
import com.kalin.music.data.db.ScreenTransitionStyle
import com.kalin.music.data.db.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "kalin_prefs")

data class UserSettings(
    // Appearance
    val themeMode: ThemeMode = ThemeMode.OBSIDIAN,
    val dynamicAccent: Boolean = true,
    val ambientGlowStrength: Float = 0.72f,
    val textOutlineEnabled: Boolean = true,
    val showAudioBadges: Boolean = true,
    val transitionStyle: ScreenTransitionStyle = ScreenTransitionStyle.AUTO,
    val visualStyle: AppVisualStyle = AppVisualStyle.MESH_GLASS_GRAIN,
    val liquidGlassEffectsEnabled: Boolean = true,
    // Playback & Audio
    val skipSilence: Boolean = false,
    val crossfadeSeconds: Int = 2,
    val loudnessNormalize: Boolean = false,
    val defaultSpeed: Float = 1.0f,
    val autoplayQueue: Boolean = true,
    val autoPauseHeadset: Boolean = true,
    val keepScreenOn: Boolean = false,
    val vinylModeDefault: Boolean = false,
    // Lyrics
    val lyricsFontSizeSp: Float = 22f,
    val autoFetchLyrics: Boolean = true,
    // Equalizer
    val eqEnabled: Boolean = true,
    val activePresetId: String = "flat",
    val bassBoost: Int = 0,
    val loudnessGainMb: Int = 0,
    val reverbPreset: Int = 0,
    val bandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_ACCENT = booleanPreferencesKey("dynamic_accent")
        val AMBIENT_GLOW = floatPreferencesKey("ambient_glow")
        val TEXT_OUTLINE = booleanPreferencesKey("text_outline")
        val SHOW_AUDIO_BADGES = booleanPreferencesKey("show_audio_badges")
        val TRANSITION_STYLE = stringPreferencesKey("transition_style")
        val VISUAL_STYLE = stringPreferencesKey("visual_style")
        val LIQUID_GLASS_EFFECTS = booleanPreferencesKey("liquid_glass_effects")

        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val LOUDNESS_NORMALIZE = booleanPreferencesKey("loudness_normalize")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val AUTOPLAY_QUEUE = booleanPreferencesKey("autoplay_queue")
        val AUTO_PAUSE_HEADSET = booleanPreferencesKey("auto_pause_headset")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val VINYL_DEFAULT = booleanPreferencesKey("vinyl_default")

        val LYRICS_FONT_SIZE = floatPreferencesKey("lyrics_font_size")
        val AUTO_FETCH_LYRICS = booleanPreferencesKey("auto_fetch_lyrics")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val ACTIVE_PRESET_ID = stringPreferencesKey("active_preset_id")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val LOUDNESS_GAIN = intPreferencesKey("loudness_gain")
        val REVERB_PRESET = intPreferencesKey("reverb_preset")
        val BAND_LEVELS = stringPreferencesKey("band_levels")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.OBSIDIAN.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.OBSIDIAN
        val transitionName = prefs[Keys.TRANSITION_STYLE] ?: ScreenTransitionStyle.AUTO.name
        val transitionStyle = ScreenTransitionStyle.entries.firstOrNull { it.name == transitionName } ?: ScreenTransitionStyle.AUTO
        val visualStyleName = prefs[Keys.VISUAL_STYLE] ?: AppVisualStyle.MESH_GLASS_GRAIN.name
        val visualStyle = AppVisualStyle.entries.firstOrNull { it.name == visualStyleName } ?: AppVisualStyle.MESH_GLASS_GRAIN
        val bandCsv = prefs[Keys.BAND_LEVELS] ?: "0,0,0,0,0"
        val bands = bandCsv.split(",").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 5 }
            ?: listOf(0, 0, 0, 0, 0)
        UserSettings(
            themeMode = themeMode,
            dynamicAccent = prefs[Keys.DYNAMIC_ACCENT] ?: true,
            ambientGlowStrength = prefs[Keys.AMBIENT_GLOW] ?: 0.72f,
            textOutlineEnabled = prefs[Keys.TEXT_OUTLINE] ?: true,
            showAudioBadges = prefs[Keys.SHOW_AUDIO_BADGES] ?: true,
            transitionStyle = transitionStyle,
            visualStyle = visualStyle,
            liquidGlassEffectsEnabled = prefs[Keys.LIQUID_GLASS_EFFECTS] ?: true,
            skipSilence = prefs[Keys.SKIP_SILENCE] ?: false,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 2,
            loudnessNormalize = prefs[Keys.LOUDNESS_NORMALIZE] ?: false,
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            autoplayQueue = prefs[Keys.AUTOPLAY_QUEUE] ?: true,
            autoPauseHeadset = prefs[Keys.AUTO_PAUSE_HEADSET] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            vinylModeDefault = prefs[Keys.VINYL_DEFAULT] ?: false,
            lyricsFontSizeSp = prefs[Keys.LYRICS_FONT_SIZE] ?: 22f,
            autoFetchLyrics = prefs[Keys.AUTO_FETCH_LYRICS] ?: true,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            activePresetId = prefs[Keys.ACTIVE_PRESET_ID] ?: "flat",
            bassBoost = prefs[Keys.BASS_BOOST] ?: 0,
            loudnessGainMb = prefs[Keys.LOUDNESS_GAIN] ?: 0,
            reverbPreset = prefs[Keys.REVERB_PRESET] ?: 0,
            bandLevels = bands,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setDynamicAccent(enabled: Boolean) = context.dataStore.edit { it[Keys.DYNAMIC_ACCENT] = enabled }
    suspend fun setAmbientGlowStrength(value: Float) = context.dataStore.edit { it[Keys.AMBIENT_GLOW] = value.coerceIn(0f, 1f) }
    suspend fun setTextOutlineEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.TEXT_OUTLINE] = enabled }
    suspend fun setShowAudioBadges(enabled: Boolean) = context.dataStore.edit { it[Keys.SHOW_AUDIO_BADGES] = enabled }
    suspend fun setTransitionStyle(style: ScreenTransitionStyle) = context.dataStore.edit { it[Keys.TRANSITION_STYLE] = style.name }
    suspend fun setVisualStyle(style: AppVisualStyle) = context.dataStore.edit { it[Keys.VISUAL_STYLE] = style.name }
    suspend fun setLiquidGlassEffectsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.LIQUID_GLASS_EFFECTS] = enabled }

    suspend fun setSkipSilence(enabled: Boolean) = context.dataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    suspend fun setCrossfadeSeconds(seconds: Int) = context.dataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 10) }
    suspend fun setLoudnessNormalize(enabled: Boolean) = context.dataStore.edit { it[Keys.LOUDNESS_NORMALIZE] = enabled }
    suspend fun setDefaultSpeed(speed: Float) = context.dataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    suspend fun setAutoplayQueue(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTOPLAY_QUEUE] = enabled }
    suspend fun setAutoPauseHeadset(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_PAUSE_HEADSET] = enabled }
    suspend fun setKeepScreenOn(enabled: Boolean) = context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    suspend fun setVinylModeDefault(enabled: Boolean) = context.dataStore.edit { it[Keys.VINYL_DEFAULT] = enabled }

    suspend fun setLyricsFontSize(sizeSp: Float) = context.dataStore.edit { it[Keys.LYRICS_FONT_SIZE] = sizeSp.coerceIn(16f, 34f) }
    suspend fun setAutoFetchLyrics(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_FETCH_LYRICS] = enabled }

    suspend fun setEqState(
        enabled: Boolean,
        presetId: String,
        bands: List<Int>,
        bassBoost: Int,
        loudnessGainMb: Int,
        reverbPreset: Int,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = enabled
            prefs[Keys.ACTIVE_PRESET_ID] = presetId
            prefs[Keys.BAND_LEVELS] = bands.joinToString(",")
            prefs[Keys.BASS_BOOST] = bassBoost.coerceIn(0, 1000)
            prefs[Keys.LOUDNESS_GAIN] = loudnessGainMb.coerceIn(0, 1500)
            prefs[Keys.REVERB_PRESET] = reverbPreset.coerceIn(0, 5)
        }
    }

    suspend fun applyBackupSettings(backup: com.kalin.music.data.backup.BackupSettings) {
        val theme = ThemeMode.entries.firstOrNull { it.name == backup.themeMode } ?: ThemeMode.OBSIDIAN
        val transition = ScreenTransitionStyle.entries.firstOrNull { it.name == backup.transitionStyle } ?: ScreenTransitionStyle.AUTO
        val visual = AppVisualStyle.entries.firstOrNull { it.name == backup.visualStyle } ?: AppVisualStyle.MESH_GLASS_GRAIN
        val safeBands = backup.bandLevels.takeIf { it.size == 5 } ?: listOf(0, 0, 0, 0, 0)
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = theme.name
            prefs[Keys.DYNAMIC_ACCENT] = backup.dynamicAccent
            prefs[Keys.AMBIENT_GLOW] = backup.ambientGlowStrength.coerceIn(0f, 1f)
            prefs[Keys.TEXT_OUTLINE] = backup.textOutlineEnabled
            prefs[Keys.SHOW_AUDIO_BADGES] = backup.showAudioBadges
            prefs[Keys.TRANSITION_STYLE] = transition.name
            prefs[Keys.VISUAL_STYLE] = visual.name
            prefs[Keys.SKIP_SILENCE] = backup.skipSilence
            prefs[Keys.CROSSFADE_SEC] = backup.crossfadeSeconds.coerceIn(0, 10)
            prefs[Keys.LOUDNESS_NORMALIZE] = backup.loudnessNormalize
            prefs[Keys.DEFAULT_SPEED] = backup.defaultSpeed.coerceIn(0.5f, 2.0f)
            prefs[Keys.AUTOPLAY_QUEUE] = backup.autoplayQueue
            prefs[Keys.AUTO_PAUSE_HEADSET] = backup.autoPauseHeadset
            prefs[Keys.KEEP_SCREEN_ON] = backup.keepScreenOn
            prefs[Keys.VINYL_DEFAULT] = backup.vinylModeDefault
            prefs[Keys.LYRICS_FONT_SIZE] = backup.lyricsFontSizeSp.coerceIn(16f, 34f)
            prefs[Keys.AUTO_FETCH_LYRICS] = backup.autoFetchLyrics
            prefs[Keys.EQ_ENABLED] = backup.eqEnabled
            prefs[Keys.ACTIVE_PRESET_ID] = backup.activePresetId
            prefs[Keys.BASS_BOOST] = backup.bassBoost.coerceIn(0, 1000)
            prefs[Keys.LOUDNESS_GAIN] = backup.loudnessGainMb.coerceIn(0, 1500)
            prefs[Keys.REVERB_PRESET] = backup.reverbPreset.coerceIn(0, 5)
            prefs[Keys.BAND_LEVELS] = safeBands.joinToString(",")
        }
    }
}
