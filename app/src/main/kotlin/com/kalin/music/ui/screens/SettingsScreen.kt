package com.kalin.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RestorePage
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kalin.music.R
import com.kalin.music.data.db.AppVisualStyle
import com.kalin.music.data.db.ScreenTransitionStyle
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.data.prefs.UserSettings
import com.kalin.music.ui.components.AnimatedGlowIconBadge
import com.kalin.music.ui.components.GlowingOutlinedText
import com.kalin.music.ui.components.KalinLiquidGlass
import com.kalin.music.ui.components.LiquidGlassTier
import com.kalin.music.ui.components.formatBytes
import com.kalin.music.ui.components.animatedLiquidGlassBorder
import com.kalin.music.ui.components.glassMeshFinish
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlass
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    totalSongs: Int,
    lyricsCount: Int,
    samplesSizeBytes: Long,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicAccent: (Boolean) -> Unit,
    onSetAmbientGlowStrength: (Float) -> Unit,
    onSetTextOutlineEnabled: (Boolean) -> Unit,
    onSetShowAudioBadges: (Boolean) -> Unit,
    onSetTransitionStyle: (ScreenTransitionStyle) -> Unit,
    onSetVisualStyle: (AppVisualStyle) -> Unit,
    onSetLiquidGlassEffectsEnabled: (Boolean) -> Unit = {},
    onSetSkipSilence: (Boolean) -> Unit,
    onSetCrossfadeSeconds: (Int) -> Unit,
    onSetLoudnessNormalize: (Boolean) -> Unit,
    onSetDefaultSpeed: (Float) -> Unit,
    onSetAutoplayQueue: (Boolean) -> Unit,
    onSetAutoPauseHeadset: (Boolean) -> Unit = {},
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetVinylModeDefault: (Boolean) -> Unit,
    onSetLyricsFontSize: (Float) -> Unit,
    onSetAutoFetchLyrics: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    onExportCsv: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onClearSearchHistory: () -> Unit,
    onClearLyricsCache: () -> Unit,
    contentBottomPadding: Dp,
) {
    val sliderColors = SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = NeonAqua,
        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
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
                GlowingOutlinedText(
                    text = "Ajustes",
                    style = MaterialTheme.typography.headlineLarge,
                    fillColor = Color.White,
                    glowColor = ElectricCyan,
                    strokeWidthDp = 1.9.dp,
                    glowRadius = 10f,
                )
                Text(
                    text = "Personalización completa sin login • brillo, audio, letras y exportación",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD4E2EE),
                )
            }
        }

        // 1. Apariencia y brillo
        item {
            SettingsCard(title = "Apariencia y brillo", icon = Icons.Rounded.Palette) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val spec = com.kalin.music.ui.theme.themePaletteFor(mode)
                        val selected = settings.themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSetThemeMode(mode) },
                            leadingIcon = {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(
                                            androidx.compose.ui.graphics.Brush.linearGradient(
                                                listOf(spec.baseColor, spec.accentB, spec.accentA)
                                            )
                                        )
                                        .border(
                                            width = 0.8.dp,
                                            color = Color.White.copy(alpha = 0.65f),
                                            shape = androidx.compose.foundation.shape.CircleShape,
                                        ),
                                )
                            },
                            label = { Text(mode.label) },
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
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}"),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Estilo visual",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "Alterna entre el fondo prisma líquido clásico y el nuevo Glassmorphism Gradient Mesh con textura Grain.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD4E2EE),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppVisualStyle.entries.forEach { style ->
                            val selected = settings.visualStyle == style
                            FilterChip(
                                selected = selected,
                                onClick = { onSetVisualStyle(style) },
                                label = { Text(style.label) },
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
                                modifier = Modifier.testTag("visual_style_chip_${style.name.lowercase()}"),
                            )
                        }
                    }
                    if (settings.visualStyle == AppVisualStyle.MESH_GLASS_GRAIN) {
                        OutlinedButton(
                            onClick = { onSetVisualStyle(AppVisualStyle.LIQUID_CLASSIC) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("revert_to_classic_style_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                tint = NeonAqua,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Volver al diseño clásico", color = Color.White)
                        }
                    }
                }
                SettingsToggleRow(
                    title = "Desenfoque y refracción Liquid Glass",
                    subtitle = "Cristal líquido con desenfoque nativo y refracción AGSL. Desactívalo para mayor fluidez y ahorro de batería.",
                    checked = settings.liquidGlassEffectsEnabled,
                    onCheckedChange = onSetLiquidGlassEffectsEnabled,
                )
                SettingsToggleRow(
                    title = "Color dinámico por pista",
                    subtitle = "Adapta pequeños detalles visuales al estilo de cada canción",
                    checked = settings.dynamicAccent,
                    onCheckedChange = onSetDynamicAccent,
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Intensidad del brillo", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = "${(settings.ambientGlowStrength * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonAqua,
                        )
                    }
                    Slider(
                        value = settings.ambientGlowStrength,
                        onValueChange = onSetAmbientGlowStrength,
                        valueRange = 0f..1f,
                        colors = sliderColors,
                        modifier = Modifier.testTag("settings_glow_slider"),
                    )
                }
                SettingsToggleRow(
                    title = "Borde negro sutil en texto",
                    subtitle = "Agrega contorno oscuro fino alrededor de títulos y encabezados",
                    checked = settings.textOutlineEnabled,
                    onCheckedChange = onSetTextOutlineEnabled,
                )
                SettingsToggleRow(
                    title = "Etiquetas de formato de audio",
                    subtitle = "Muestra STREAM, FLAC, WAV, M4A, MP3 y OPUS en cada pista",
                    checked = settings.showAudioBadges,
                    onCheckedChange = onSetShowAudioBadges,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Animación entre pantallas",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "Mixto usa Carrusel en pestañas, Zipper en detalles y Zoom out en el reproductor",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD4E2EE),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ScreenTransitionStyle.entries.forEach { style ->
                            val selected = settings.transitionStyle == style
                            FilterChip(
                                selected = selected,
                                onClick = { onSetTransitionStyle(style) },
                                label = { Text(style.label) },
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
                                modifier = Modifier.testTag("transition_chip_${style.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }

        // 2. Reproducción y audio
        item {
            SettingsCard(title = "Reproducción y audio", icon = Icons.Rounded.GraphicEq) {
                SettingsToggleRow(
                    title = "Omitir silencios",
                    subtitle = "Salta automáticamente pausas silenciosas en pistas y audios",
                    checked = settings.skipSilence,
                    onCheckedChange = onSetSkipSilence,
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Transición suave (Crossfade)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = if (settings.crossfadeSeconds == 0) "Desactivado" else "${settings.crossfadeSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonAqua,
                        )
                    }
                    Text(
                        text = "Suaviza el volumen al iniciar y terminar cada pista",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD4E2EE),
                    )
                    Slider(
                        value = settings.crossfadeSeconds.toFloat(),
                        onValueChange = { onSetCrossfadeSeconds(it.toInt()) },
                        valueRange = 0f..10f,
                        steps = 9,
                        colors = sliderColors,
                        modifier = Modifier.testTag("settings_crossfade_slider"),
                    )
                }
                SettingsToggleRow(
                    title = "Normalizar volumen",
                    subtitle = "Aplica un ligero realce para pistas con volumen bajo",
                    checked = settings.loudnessNormalize,
                    onCheckedChange = onSetLoudnessNormalize,
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Velocidad por defecto", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = String.format(Locale.US, "%.2fx", settings.defaultSpeed),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonAqua,
                        )
                    }
                    Slider(
                        value = settings.defaultSpeed,
                        onValueChange = {
                            val snapped = (kotlin.math.round(it * 20f) / 20f).coerceIn(0.5f, 2.0f)
                            onSetDefaultSpeed(snapped)
                        },
                        valueRange = 0.5f..2.0f,
                        colors = sliderColors,
                        modifier = Modifier.testTag("settings_speed_slider"),
                    )
                }
                SettingsToggleRow(
                    title = "Reproducción continua",
                    subtitle = "Sigue reproduciendo automáticamente la siguiente canción",
                    checked = settings.autoplayQueue,
                    onCheckedChange = onSetAutoplayQueue,
                )
                SettingsToggleRow(
                    title = "Pausar / retomar con audífonos",
                    subtitle = "Pausa al desconectar y retoma al volver a conectar Bluetooth o cable (sin permisos extra)",
                    checked = settings.autoPauseHeadset,
                    onCheckedChange = onSetAutoPauseHeadset,
                )
            }
        }

        // 3. Laboratorio de audio y DSP
        item {
            SettingsCard(title = "Laboratorio de audio", icon = Icons.Rounded.Equalizer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenEqualizer)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Ecualizador de 5 bandas y efectos", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            "Bandas EQ, refuerzo de bajos, volumen, reverberación, velocidad y tono",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD4E2EE),
                        )
                    }
                    Text("Abrir", style = MaterialTheme.typography.labelLarge, color = NeonAqua)
                }
            }
        }

        // 4. Reproductor y letras
        item {
            SettingsCard(title = "Reproductor y letras", icon = Icons.Rounded.Lyrics) {
                SettingsToggleRow(
                    title = "Mantener pantalla encendida",
                    subtitle = "Evita que se apague la pantalla mientras escuchas o lees letras",
                    checked = settings.keepScreenOn,
                    onCheckedChange = onSetKeepScreenOn,
                )
                SettingsToggleRow(
                    title = "Vista vinilo por defecto",
                    subtitle = "Abre el reproductor mostrando el disco girando",
                    checked = settings.vinylModeDefault,
                    onCheckedChange = onSetVinylModeDefault,
                )
                SettingsToggleRow(
                    title = "Buscar letras automáticamente",
                    subtitle = "Busca letras sincronizadas en LRCLib al iniciar cada pista",
                    checked = settings.autoFetchLyrics,
                    onCheckedChange = onSetAutoFetchLyrics,
                )
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tamaño de letra sincronizada", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = "${settings.lyricsFontSizeSp.toInt()} sp",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonAqua,
                        )
                    }
                    Slider(
                        value = settings.lyricsFontSizeSp,
                        onValueChange = onSetLyricsFontSize,
                        valueRange = 16f..34f,
                        colors = sliderColors,
                        modifier = Modifier.testTag("settings_lyrics_size_slider"),
                    )
                }
            }
        }

        // 5. Biblioteca, exportación y almacenamiento
        item {
            SettingsCard(title = "Biblioteca y almacenamiento", icon = Icons.Rounded.Storage) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pistas en biblioteca", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Text("$totalSongs", style = MaterialTheme.typography.labelMedium, color = NeonAqua)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Letras guardadas", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Text("$lyricsCount", style = MaterialTheme.typography.labelMedium, color = NeonAqua)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Muestras integradas", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Text(formatBytes(samplesSizeBytes), style = MaterialTheme.typography.labelMedium, color = NeonAqua)
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onExportCsv,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = AquaAbyss,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, NeonPurple.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                        .testTag("settings_export_csv_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar biblioteca CSV")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_export_backup_button"),
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = NeonAqua, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Respaldo .json", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_import_backup_button"),
                    ) {
                        Icon(Icons.Rounded.RestorePage, contentDescription = null, tint = NeonAqua, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurar", color = Color.White)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onClearSearchHistory, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Historial", color = Color.White)
                    }
                    OutlinedButton(onClick = onClearLyricsCache, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Letras", color = Color.White)
                    }
                }
            }
        }

        // 6. Acerca de y créditos (Hard Rule 1 & Hard Rule 2 de AGENTS.md)
        item {
            SettingsCard(title = stringResource(R.string.credits_title), icon = Icons.Rounded.Info) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = R.drawable.img_kalin_logo,
                        contentDescription = "Logo Kalin Music 503",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, FrostedBorder, RoundedCornerShape(14.dp)),
                    )
                    Column {
                        GlowingOutlinedText(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fillColor = Color.White,
                            glowColor = ElectricCyan,
                            strokeWidthDp = 1.4.dp,
                            glowRadius = 9f,
                        )
                        Text(
                            text = "v1.2.0 • GPL-3.0 • Sin anuncios • Sin login",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonAqua,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.credits_mochy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.credits_upstream_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD4E2EE),
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    val cardShape = RoundedCornerShape(24.dp)
    KalinLiquidGlass(
        shape = cardShape,
        tier = LiquidGlassTier.CARD,
        elevation = 8.dp,
        rimAlpha = 0.92f,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedGlowIconBadge(
                    icon = icon,
                    sizeDp = 36.dp,
                    iconSizeDp = 18.dp,
                    tint = Color.White,
                )
                GlowingOutlinedText(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fillColor = Color.White,
                    glowColor = ElectricCyan,
                    strokeWidthDp = 1.3.dp,
                    glowRadius = 7f,
                )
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD4E2EE))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeonPurple,
                uncheckedThumbColor = Color(0xFFD4E2EE),
                uncheckedTrackColor = Color(0x66000C3B),
                uncheckedBorderColor = FrostedBorder.copy(alpha = 0.5f),
            ),
        )
    }
}
