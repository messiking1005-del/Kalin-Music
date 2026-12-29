package com.kalin.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.pow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kalin.music.data.db.PlaylistWithSongs
import com.kalin.music.data.db.SongEntity
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlassMenu
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NovaViolet

private val DialogSurfaceColor = FrostedGlassMenu

/**
 * Ventana flotante Liquid Glass con entrada elástica suave, borde luminoso animado
 * Nova Violet ↔ Aqua Cyan e icono con anillo giratorio coordinado con el botón Play.
 */
@Composable
private fun LiquidGlassAnimatedDialog(
    title: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    buttons: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val enterProgress = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var startNanos = -1L
        while (enterProgress.floatValue < 1f) {
            withFrameNanos { now ->
                if (startNanos < 0L) startNanos = now
                val p = ((now - startNanos) / 260_000_000f).coerceIn(0f, 1f)
                // easeOutCubic
                enterProgress.floatValue = 1f - (1f - p).pow(3)
            }
        }
    }
    val shape = RoundedCornerShape(28.dp)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = DialogSurfaceColor,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = enterProgress.floatValue
                    val s = 0.88f + 0.12f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
                .shadow(
                    elevation = 24.dp,
                    shape = shape,
                    ambientColor = MidnightLyricsBase,
                    spotColor = NovaViolet.copy(alpha = 0.50f),
                )
                .animatedLiquidGlassBorder(
                    shape = shape,
                    widthDp = 1.35.dp,
                    durationSec = 4.6f,
                    alphaScale = 1.05f,
                ),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AnimatedGlowIconBadge(
                        icon = icon,
                        sizeDp = 42.dp,
                        iconSizeDp = 21.dp,
                        tint = AquaCyanSoft,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                }
                content()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    buttons()
                }
            }
        }
    }
}

@Composable
fun PlaylistEditorDialog(
    dialogTitle: String,
    initialName: String = "",
    initialDescription: String = "",
    confirmLabel: String = "Guardar",
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AquaCyan,
        unfocusedBorderColor = FrostedBorder,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = AquaCyanSoft,
        unfocusedLabelColor = Color(0xFFD4E2EE),
    )

    LiquidGlassAnimatedDialog(
        title = dialogTitle,
        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = NeonAqua) }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), description.trim()) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AquaAbyss),
                modifier = Modifier.testTag("playlist_save_button"),
            ) {
                Text(confirmLabel)
            }
        },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre de la playlist") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("playlist_name_input"),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Descripción (opcional)") },
            maxLines = 3,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun AddToPlaylistDialog(
    song: SongEntity,
    playlists: List<PlaylistWithSongs>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistWithSongs) -> Unit,
    onCreateNew: () -> Unit,
) {
    val itemBorder = rememberLiquidGlassBorderBrush(durationMs = 9200, alphaScale = 0.72f)
    LiquidGlassAnimatedDialog(
        title = "Agregar a playlist",
        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cerrar", color = NeonAqua) }
        },
    ) {
        Text(
            text = "${song.title} • ${song.artist}",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFD4E2EE),
        )
        Spacer(Modifier.height(2.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0x36FFFFFF),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.95.dp, itemBorder, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    onDismiss()
                    onCreateNew()
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedGlowIconBadge(
                    icon = Icons.Rounded.Add,
                    sizeDp = 32.dp,
                    iconSizeDp = 18.dp,
                    tint = NeonAqua,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Nueva playlist",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            }
        }
        playlists.forEach { pw ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onSelectPlaylist(pw)
                        onDismiss()
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(
                    artworkUri = pw.playlist.artworkUri,
                    contentDescription = pw.playlist.name,
                    accentHex = pw.playlist.accentHex,
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(40.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(pw.playlist.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "${pw.songs.size} pista(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD4E2EE),
                    )
                }
            }
        }
    }
}

@Composable
fun SleepTimerDialog(
    activeMinutes: Int,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
) {
    val options = listOf(0, 10, 15, 30, 45, 60)
    val selectedBorder = rememberLiquidGlassBorderBrush(durationMs = 6800, alphaScale = 1f)

    LiquidGlassAnimatedDialog(
        title = "Temporizador",
        icon = Icons.Rounded.Bedtime,
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Listo", color = NeonAqua) }
        },
    ) {
        Text(
            text = if (activeMinutes > 0) "La música se pausará en ~$activeMinutes min."
            else "Detén la música automáticamente después de cierto tiempo.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFD4E2EE),
        )
        Spacer(Modifier.height(2.dp))
        options.forEach { min ->
            val label = if (min == 0) "Desactivado" else "$min minutos"
            val selected = activeMinutes == min
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) Color(0x4DFFFFFF) else Color(0x28FFFFFF),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (selected) Modifier.border(1.0.dp, selectedBorder, RoundedCornerShape(12.dp))
                        else Modifier.border(0.7.dp, FrostedBorder.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onSelectMinutes(min)
                        onDismiss()
                    },
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) Color.White else Color(0xFFD4E2EE),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}

@Composable
fun SaveEqPresetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AquaCyan,
        unfocusedBorderColor = FrostedBorder,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = AquaCyanSoft,
        unfocusedLabelColor = Color(0xFFD4E2EE),
    )

    LiquidGlassAnimatedDialog(
        title = "Guardar preajuste EQ",
        icon = Icons.Rounded.Equalizer,
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = NeonAqua) }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { if (name.isNotBlank()) onSave(name.trim()) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AquaAbyss),
            ) {
                Text("Guardar")
            }
        },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre del preajuste") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
