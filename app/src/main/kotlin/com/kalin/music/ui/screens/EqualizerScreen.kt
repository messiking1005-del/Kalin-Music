package com.kalin.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.kalin.music.ui.components.AnimatedGlassCircleButton
import com.kalin.music.ui.components.AnimatedGlowIconButton
import com.kalin.music.ui.components.AudioFormatBadge
import com.kalin.music.ui.components.GlowingOutlinedText
import com.kalin.music.ui.components.SaveEqPresetDialog
import com.kalin.music.ui.components.animatedLiquidGlassBorder
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlass
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple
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

    val sliderColors = SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = NeonAqua,
        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
    )
    val eqCardShape = RoundedCornerShape(24.dp)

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
            .background(Color.Transparent),
        contentPadding = PaddingValues(bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = "Volver",
                        onClick = onBack,
                        sizeDp = 42.dp,
                        iconSizeDp = 24.dp,
                    )
                    Column {
                        GlowingOutlinedText(
                            text = "Ecualizador",
                            style = MaterialTheme.typography.headlineMedium,
                            fillColor = Color.White,
                            glowColor = ElectricCyan,
                            strokeWidthDp = 1.7.dp,
                            glowRadius = 9f,
                        )
                        AudioFormatBadge(
                            label = if (fxState.hardwareAttached) "DSP ACTIVO" else "LISTO AL REPRODUCIR",
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Guardar preajuste EQ",
                        onClick = { showSaveDialog = true },
                        sizeDp = 40.dp,
                        iconSizeDp = 20.dp,
                    )
                    Switch(
                        checked = fxState.enabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NeonPurple,
                            uncheckedThumbColor = Color(0xFFD4E2EE),
                            uncheckedTrackColor = Color(0x66000C3B),
                            uncheckedBorderColor = FrostedBorder.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.testTag("eq_master_switch"),
                    )
                }
            }
        }

        // Preajustes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlowingOutlinedText(
                    text = "Preajustes",
                    style = MaterialTheme.typography.titleLarge,
                    fillColor = Color.White,
                    glowColor = ElectricCyan,
                    strokeWidthDp = 1.3.dp,
                    glowRadius = 7f,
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
                                    AnimatedGlowIconButton(onClick = { onDeletePreset(preset.id) }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Eliminar preajuste ${preset.name}",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0x30FFFFFF),
                                labelColor = Color.White,
                                selectedContainerColor = Color.White,
                                selectedLabelColor = AquaAbyss,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = FrostedBorder.copy(alpha = 0.45f),
                                selectedBorderColor = Color.White,
                            ),
                        )
                    }
                }
            }
        }

        // Ecualizador gráfico de 5 bandas
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = FrostedGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .animatedLiquidGlassBorder(eqCardShape, widthDp = 1.2.dp, durationSec = 5.4f, alphaScale = 0.92f),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Ecualizador de 5 bandas", style = MaterialTheme.typography.titleLarge, color = Color.White)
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
                                color = NeonAqua,
                                modifier = Modifier.width(56.dp),
                            )
                            Slider(
                                value = valMb.toFloat(),
                                onValueChange = { onBandChange(idx, it.toInt()) },
                                valueRange = fxState.bandRangeMinMb.toFloat()..fxState.bandRangeMaxMb.toFloat(),
                                enabled = fxState.enabled,
                                colors = sliderColors,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = String.format(Locale.US, "%+.1f dB", db),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.width(54.dp),
                            )
                        }
                    }
                }
            }
        }

        // Dinámica y graves
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = FrostedGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .animatedLiquidGlassBorder(eqCardShape, widthDp = 1.2.dp, durationSec = 5.8f, alphaScale = 0.92f),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Dinámica y graves", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Refuerzo de bajos", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("${fxState.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = NeonAqua)
                        }
                        Slider(
                            value = fxState.bassBoostStrength.toFloat(),
                            onValueChange = { onBassBoostChange(it.toInt()) },
                            valueRange = 0f..1000f,
                            enabled = fxState.enabled,
                            colors = sliderColors,
                        )
                    }
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Ganancia de volumen", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                String.format(Locale.US, "+%.1f dB", fxState.loudnessGainMb / 100f),
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonAqua,
                            )
                        }
                        Slider(
                            value = fxState.loudnessGainMb.toFloat(),
                            onValueChange = { onLoudnessChange(it.toInt()) },
                            valueRange = 0f..1500f,
                            enabled = fxState.enabled,
                            colors = sliderColors,
                        )
                    }
                }
            }
        }

        // Reverberación
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = FrostedGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .animatedLiquidGlassBorder(eqCardShape, widthDp = 1.2.dp, durationSec = 6.2f, alphaScale = 0.92f),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Reverberación de sala", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reverbNames.indices.toList()) { idx ->
                            val selected = fxState.reverbPreset == idx
                            FilterChip(
                                selected = selected,
                                onClick = { onReverbChange(idx) },
                                enabled = fxState.enabled,
                                label = { Text(reverbNames[idx]) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color(0x30FFFFFF),
                                    labelColor = Color.White,
                                    selectedContainerColor = Color.White,
                                    selectedLabelColor = AquaAbyss,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = fxState.enabled,
                                    selected = selected,
                                    borderColor = FrostedBorder.copy(alpha = 0.45f),
                                    selectedBorderColor = Color.White,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Velocidad y tono
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = FrostedGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .animatedLiquidGlassBorder(eqCardShape, widthDp = 1.2.dp, durationSec = 6.6f, alphaScale = 0.92f),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Velocidad y tono", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Velocidad de reproducción", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(String.format(Locale.US, "%.2fx", speed), style = MaterialTheme.typography.labelMedium, color = NeonAqua)
                        }
                        Slider(value = speed, onValueChange = onSpeedChange, valueRange = 0.5f..2.0f, colors = sliderColors)
                    }
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tono (Pitch)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(String.format(Locale.US, "%.2fx", pitch), style = MaterialTheme.typography.labelMedium, color = NeonAqua)
                        }
                        Slider(value = pitch, onValueChange = onPitchChange, valueRange = 0.75f..1.5f, colors = sliderColors)
                    }
                }
            }
        }
    }
}
