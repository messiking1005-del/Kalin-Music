package com.kalin.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.prefs.SongBookmark
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlassMenu
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.SteelSilver

private val quickBookmarkLabels = listOf("Intro", "Coro", "Solo", "Drop", "Puente", "Final")

@Composable
fun SongBookmarksDialog(
    song: SongEntity,
    currentPositionMs: Long,
    bookmarks: List<SongBookmark>,
    onAddBookmark: (Long, String) -> Unit,
    onJumpToBookmark: (Long) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var note by remember { mutableStateOf("") }
    val shape = RoundedCornerShape(26.dp)

    Dialog(onDismissRequest = onDismiss) {
        KalinLiquidGlass(
            shape = shape,
            tier = LiquidGlassTier.HERO,
            tintColor = FrostedGlassMenu.copy(alpha = 0.74f),
            elevation = 24.dp,
            rimAlpha = 1.04f,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Bookmarks, contentDescription = null, tint = AquaCyanSoft)
                        Column {
                            Text("Marcadores de momento", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(song.title, style = MaterialTheme.typography.bodyMedium, color = SteelSilver, maxLines = 1)
                        }
                    }
                    AnimatedGlowIconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                // Etiquetas rápidas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickBookmarkLabels.forEach { preset ->
                        FilterChip(
                            selected = note.equals(preset, ignoreCase = true),
                            onClick = { note = preset },
                            label = { Text(preset, color = if (note.equals(preset, ignoreCase = true)) MidnightLyricsBase else Color.White) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0x33FFFFFF),
                                selectedContainerColor = AquaCyanSoft,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = note.equals(preset, ignoreCase = true),
                                borderColor = FrostedBorder.copy(alpha = 0.4f),
                                selectedBorderColor = Color.White,
                            ),
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 60) note = it },
                    placeholder = { Text("Nota opcional (ej. coro favorito)", color = SteelSilver.copy(alpha = 0.65f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = AquaCyan,
                        unfocusedBorderColor = FrostedBorder.copy(alpha = 0.55f),
                        cursorColor = AquaCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookmark_note_input"),
                )

                Button(
                    onClick = {
                        onAddBookmark(currentPositionMs, note.ifBlank { "Momento guardado" })
                        note = ""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = MidnightLyricsBase,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_bookmark_button"),
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar minuto ${formatDuration(currentPositionMs)}")
                }

                if (bookmarks.isEmpty()) {
                    Text(
                        text = "Aún no tienes momentos guardados en esta canción.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelSilver.copy(alpha = 0.8f),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(bookmarks, key = { it.id }) { bm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x2EFFFFFF))
                                    .border(0.9.dp, FrostedBorder.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        onJumpToBookmark(bm.positionMs)
                                        onDismiss()
                                    }
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AquaCyan.copy(alpha = 0.3f),
                                ) {
                                    Text(
                                        text = formatDuration(bm.positionMs),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = bm.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                )
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Ir a este momento",
                                    tint = AquaCyanSoft,
                                    modifier = Modifier.size(20.dp),
                                )
                                AnimatedGlowIconButton(onClick = { onRemoveBookmark(bm.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar marcador",
                                        tint = SteelSilver,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
