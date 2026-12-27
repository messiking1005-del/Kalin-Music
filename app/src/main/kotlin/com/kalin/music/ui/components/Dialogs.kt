package com.kalin.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kalin.music.data.db.PlaylistWithSongs
import com.kalin.music.data.db.SongEntity
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.NeonAqua

private val DialogSurfaceColor = Color(0xF008424F)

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

    AlertDialog(
        containerColor = DialogSurfaceColor,
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle, style = MaterialTheme.typography.titleLarge, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la playlist") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), description.trim()) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AquaAbyss),
                modifier = Modifier.testTag("playlist_save_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = NeonAqua) }
        },
    )
}

@Composable
fun AddToPlaylistDialog(
    song: SongEntity,
    playlists: List<PlaylistWithSongs>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistWithSongs) -> Unit,
    onCreateNew: () -> Unit,
) {
    AlertDialog(
        containerColor = DialogSurfaceColor,
        onDismissRequest = onDismiss,
        title = { Text("Agregar a playlist", style = MaterialTheme.typography.titleLarge, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${song.title} • ${song.artist}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD9F7FA),
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x36FFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onCreateNew()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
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
                                color = Color(0xFFD9F7FA),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar", color = NeonAqua) }
        },
    )
}

@Composable
fun SleepTimerDialog(
    activeMinutes: Int,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
) {
    val options = listOf(0, 10, 15, 30, 45, 60)
    AlertDialog(
        containerColor = DialogSurfaceColor,
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = NeonAqua) },
        title = { Text("Temporizador", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (activeMinutes > 0) "La música se pausará en ~$activeMinutes min."
                    else "Detén la música automáticamente después de cierto tiempo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD9F7FA),
                )
                Spacer(Modifier.height(6.dp))
                options.forEach { min ->
                    val label = if (min == 0) "Desactivado" else "$min minutos"
                    val selected = activeMinutes == min
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) Color(0x4DFFFFFF) else Color(0x28FFFFFF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectMinutes(min)
                                onDismiss()
                            },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) Color.White else Color(0xFFD9F7FA),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Listo", color = NeonAqua) }
        },
    )
}

@Composable
fun SaveEqPresetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        containerColor = DialogSurfaceColor,
        onDismissRequest = onDismiss,
        title = { Text("Guardar preajuste EQ", color = Color.White) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre del preajuste") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name.trim()) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AquaAbyss),
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = NeonAqua) }
        },
    )
}
