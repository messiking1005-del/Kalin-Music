package com.kalin.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kalin.music.R
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.data.prefs.UserSettings
import com.kalin.music.ui.components.formatBytes

@Composable
fun SettingsScreen(
    settings: UserSettings,
    totalSongs: Int,
    lyricsCount: Int,
    samplesSizeBytes: Long,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicAccent: (Boolean) -> Unit,
    onSetLoudnessNormalize: (Boolean) -> Unit,
    onSetLyricsFontSize: (Float) -> Unit,
    onSetShowAudioBadges: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearLyricsCache: () -> Unit,
    contentBottomPadding: Dp,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A225A).copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    )
                )
            ),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                com.kalin.music.ui.components.GlowingOutlinedText(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    fillColor = com.kalin.music.ui.theme.ChromeSilver,
                    glowColor = com.kalin.music.ui.theme.ElectricCyan,
                    strokeWidthDp = 1.6.dp,
                    glowRadius = 14f,
                )
                Text(
                    text = "Appearance, audio playback, storage & open-source credits",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Appearance Card
        item {
            SettingsCard(title = "Appearance", icon = Icons.Rounded.Palette) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label.replace(" Dark", "").replace("Follow ", "")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
                SettingsToggleRow(
                    title = "Dynamic Track Accent",
                    subtitle = "Tint buttons and player glow to each track's artwork",
                    checked = settings.dynamicAccent,
                    onCheckedChange = onSetDynamicAccent,
                )
                SettingsToggleRow(
                    title = "Audio Format Badges",
                    subtitle = "Show FLAC, WAV, MP3, and OPUS tags on track rows",
                    checked = settings.showAudioBadges,
                    onCheckedChange = onSetShowAudioBadges,
                )
            }
        }

        // Playback & Lyrics Card
        item {
            SettingsCard(title = "Playback & Lyrics", icon = Icons.Rounded.Equalizer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenEqualizer)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Audio Lab & Equalizer", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "5-band EQ, Bass Boost, Reverb, Speed & Pitch",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("Open", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                SettingsToggleRow(
                    title = "Loudness Normalization",
                    subtitle = "Apply gentle gain boost for quieter tracks",
                    checked = settings.loudnessNormalize,
                    onCheckedChange = onSetLoudnessNormalize,
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Synced Lyrics Font Size", style = MaterialTheme.typography.titleMedium)
                        Text("${settings.lyricsFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.lyricsFontSizeSp,
                        onValueChange = onSetLyricsFontSize,
                        valueRange = 16f..34f,
                    )
                }
            }
        }

        // Storage Card
        item {
            SettingsCard(title = "Storage", icon = Icons.Rounded.Storage) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Library tracks", style = MaterialTheme.typography.bodyLarge)
                    Text("$totalSongs", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Cached synced lyrics", style = MaterialTheme.typography.bodyLarge)
                    Text("$lyricsCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Built-in audio samples", style = MaterialTheme.typography.bodyLarge)
                    Text(formatBytes(samplesSizeBytes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onClearSearchHistory, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Search")
                    }
                    OutlinedButton(onClick = onClearLyricsCache, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Lyrics")
                    }
                }
            }
        }

        // About & Mochy Credits Card (Honoring AGENTS.md Hard Rule 1 & Hard Rule 2)
        item {
            SettingsCard(title = stringResource(R.string.credits_title), icon = Icons.Rounded.Info) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    coil3.compose.AsyncImage(
                        model = R.drawable.img_kalin_logo,
                        contentDescription = "Kalin Music 503 Emblem",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .width(56.dp)
                            .height(56.dp)
                            .border(1.5.dp, com.kalin.music.ui.theme.NeonAqua, RoundedCornerShape(14.dp)),
                    )
                    Column {
                        com.kalin.music.ui.components.GlowingOutlinedText(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fillColor = com.kalin.music.ui.theme.ChromeSilver,
                            glowColor = com.kalin.music.ui.theme.ElectricCyan,
                            strokeWidthDp = 1.2.dp,
                            glowRadius = 11f,
                        )
                        Text(
                            text = "v1.0.0 • GPL-3.0 • Zero ads",
                            style = MaterialTheme.typography.labelMedium,
                            color = com.kalin.music.ui.theme.NeonAqua,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.credits_mochy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.credits_upstream_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
