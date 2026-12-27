package com.kalin.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kalin.music.data.db.EqPresetEntity
import com.kalin.music.playback.AudioFxState
import com.kalin.music.ui.components.AudioFormatBadge
import com.kalin.music.ui.components.SaveEqPresetDialog
import java.util.Locale

@Composable
fun EqualizerScreen(
    fxState: AudioFxState,
    presets: List<EqPresetEntity>,
    reverbNames: List<String>,
    speed: Float,
    pitch: Float,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPresetEntity) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onReverbChange: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onSavePreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    contentBottomPadding: Dp,
) {
    BackHandler(onBack = onBack)
    var showSaveDialog by remember { mutableStateOf(false) }

    if (showSaveDialog) {
        SaveEqPresetDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                onSavePreset(name)
                showSaveDialog = false
            },
        )
    }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        com.kalin.music.ui.components.GlowingOutlinedText(
                            text = "Audio Lab & EQ",
                            style = MaterialTheme.typography.headlineMedium,
                            fillColor = com.kalin.music.ui.theme.ChromeSilver,
                            glowColor = com.kalin.music.ui.theme.ElectricCyan,
                            strokeWidthDp = 1.5.dp,
                            glowRadius = 13f,
                        )
                        AudioFormatBadge(
                            label = if (fxState.hardwareAttached) "DSP SESSION ACTIVE" else "READY ON PLAY",
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showSaveDialog = true }) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save EQ preset")
                    }
                    Switch(
                        checked = fxState.enabled,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.testTag("eq_master_switch"),
                    )
                }
            }
        }

        // Preset selector row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(presets, key = { it.id }) { preset ->
                        val selected = preset.id == fxState.activePresetId
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.name) },
                            trailingIcon = if (!preset.isBuiltIn) {
                                {
                                    IconButton(
                                        onClick = { onDeletePreset(preset.id) },
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Delete preset ${preset.name}",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
            }
        }

        // 5-Band Graphic Equalizer Card
        item {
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("5-Band Equalizer", style = MaterialTheme.typography.titleLarge)
                    fxState.bandLabels.forEachIndexed { idx, label ->
                        val valMb = fxState.bandLevelsMb.getOrElse(idx) { 0 }
                        val db = valMb / 100f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.width(56.dp),
                            )
                            Slider(
                                value = valMb.toFloat(),
                                onValueChange = { onBandChange(idx, it.toInt()) },
                                valueRange = fxState.bandRangeMinMb.toFloat()..fxState.bandRangeMaxMb.toFloat(),
                                enabled = fxState.enabled,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", db),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(54.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bass Boost & Loudness Enhancer Card
        item {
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
                    Text("Dynamics & Warmth", style = MaterialTheme.typography.titleLarge)
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bass Boost", style = MaterialTheme.typography.titleMedium)
                            Text("${fxState.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = fxState.bassBoostStrength.toFloat(),
                            onValueChange = { onBassBoostChange(it.toInt()) },
                            valueRange = 0f..1000f,
                            enabled = fxState.enabled,
                        )
                    }
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Loudness Gain", style = MaterialTheme.typography.titleMedium)
                            Text(
                                String.format(Locale.US, "+%.1f dB", fxState.loudnessGainMb / 100f),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = fxState.loudnessGainMb.toFloat(),
                            onValueChange = { onLoudnessChange(it.toInt()) },
                            valueRange = 0f..1500f,
                            enabled = fxState.enabled,
                        )
                    }
                }
            }
        }

        // Reverb Presets Card
        item {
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Room Reverb", style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reverbNames.indices.toList()) { idx ->
                            FilterChip(
                                selected = fxState.reverbPreset == idx,
                                onClick = { onReverbChange(idx) },
                                enabled = fxState.enabled,
                                label = { Text(reverbNames[idx]) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Tempo / Speed & Pitch
        item {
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
                    Text("Tempo & Pitch", style = MaterialTheme.typography.titleLarge)
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Playback Speed", style = MaterialTheme.typography.titleMedium)
                            Text(String.format(Locale.US, "%.2fx", speed), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = speed, onValueChange = onSpeedChange, valueRange = 0.5f..2.0f)
                    }
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Pitch", style = MaterialTheme.typography.titleMedium)
                            Text(String.format(Locale.US, "%.2fx", pitch), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = pitch, onValueChange = onPitchChange, valueRange = 0.75f..1.5f)
                    }
                }
            }
        }
    }
}
