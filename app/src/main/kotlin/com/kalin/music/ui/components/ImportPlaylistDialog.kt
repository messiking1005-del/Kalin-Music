package com.kalin.music.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kalin.music.data.online.PlaylistImporter
import com.kalin.music.data.online.PlaylistSource
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlassMenu
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NovaViolet

@Composable
fun ImportPlaylistDialog(
    isImporting: Boolean,
    statusText: String?,
    errorText: String?,
    onDismiss: () -> Unit,
    onImport: (url: String, downloadAll: Boolean) -> Unit,
) {
    val context = LocalContext.current
    var url by remember { mutableStateOf("") }
    var downloadAll by remember { mutableStateOf(false) }
    val detected = remember(url) { PlaylistImporter.detectSource(url) }
    val shape = RoundedCornerShape(28.dp)

    Dialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !isImporting, dismissOnClickOutside = !isImporting),
    ) {
        Surface(
            shape = shape,
            color = FrostedGlassMenu,
            modifier = Modifier
                .fillMaxWidth()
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
                        icon = Icons.Rounded.PlaylistAddCheck,
                        sizeDp = 42.dp,
                        iconSizeDp = 21.dp,
                        tint = AquaCyanSoft,
                    )
                    Text(
                        text = "Importar playlist",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                }

                Text(
                    text = "Pega el enlace público de una playlist de YouTube, YouTube Music, Spotify o Apple Music.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD4E2EE),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        PlaylistSource.YOUTUBE,
                        PlaylistSource.SPOTIFY,
                        PlaylistSource.APPLE_MUSIC,
                    ).forEach { src ->
                        val active = detected == src
                        Surface(
                            shape = CircleShape,
                            color = if (active) Color(0x5500C9C9) else Color(0x24FFFFFF),
                            modifier = Modifier.border(
                                width = if (active) 1.2.dp else 0.7.dp,
                                color = if (active) AquaCyan else FrostedBorder.copy(alpha = 0.3f),
                                shape = CircleShape,
                            ),
                        ) {
                            Text(
                                text = src.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (active) Color.White else Color(0xFFD4E2EE),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    enabled = !isImporting,
                    label = { Text("Enlace de la playlist") },
                    placeholder = { Text("https://open.spotify.com/playlist/...") },
                    singleLine = false,
                    maxLines = 3,
                    trailingIcon = {
                        IconButton(
                            enabled = !isImporting,
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = cm?.primaryClip
                                val pasted = if (clip != null && clip.itemCount > 0) {
                                    clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                } else ""
                                if (pasted.isNotBlank()) url = pasted.trim()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Pegar enlace",
                                tint = NeonAqua,
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AquaCyan,
                        unfocusedBorderColor = FrostedBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = AquaCyanSoft,
                        unfocusedLabelColor = Color(0xFFD4E2EE),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_playlist_url_input"),
                )

                val toggleShape = RoundedCornerShape(16.dp)
                Surface(
                    shape = toggleShape,
                    color = if (downloadAll) Color(0x3000C9C9) else Color(0x1CFFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 0.9.dp,
                            color = if (downloadAll) AquaCyan.copy(alpha = 0.7f) else FrostedBorder.copy(alpha = 0.35f),
                            shape = toggleShape,
                        )
                        .clickable(enabled = !isImporting) { downloadAll = !downloadAll }
                        .testTag("import_playlist_download_all_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadForOffline,
                            contentDescription = null,
                            tint = if (downloadAll) AquaCyanSoft else Color(0xFFD4E2EE),
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Descargar toda la playlist",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                            Text(
                                text = "Descarga audios directos; en YouTube guarda fichas y letras sin conexión.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD4E2EE),
                            )
                        }
                        Switch(
                            checked = downloadAll,
                            onCheckedChange = { if (!isImporting) downloadAll = it },
                            enabled = !isImporting,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AquaAbyss,
                                checkedTrackColor = AquaCyan,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0x44FFFFFF),
                            ),
                            modifier = Modifier.testTag("import_playlist_download_all_switch"),
                        )
                    }
                }

                if (isImporting) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = AquaCyan,
                            trackColor = Color(0x33FFFFFF),
                        )
                        Text(
                            text = statusText ?: "Importando playlist...",
                            style = MaterialTheme.typography.bodySmall,
                            color = AquaCyanSoft,
                        )
                    }
                }

                if (!errorText.isNullOrBlank() && !isImporting) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFB4AB),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x33B3261E), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        enabled = !isImporting,
                        onClick = onDismiss,
                    ) {
                        Text("Cancelar", color = NeonAqua)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !isImporting && url.isNotBlank(),
                        onClick = { onImport(url.trim(), downloadAll) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = AquaAbyss,
                        ),
                        modifier = Modifier.testTag("import_playlist_confirm_button"),
                    ) {
                        Text("Importar")
                    }
                }
            }
        }
    }
}
