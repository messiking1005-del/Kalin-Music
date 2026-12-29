package com.kalin.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.online.YouTubeMusicClient
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlassMenu
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NovaViolet
import kotlin.math.pow

@Composable
fun SongActionsMenuDialog(
    song: SongEntity,
    isVideoMode: Boolean,
    isDownloaded: Boolean,
    isDisliked: Boolean,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onDislike: () -> Unit,
    onShare: () -> Unit,
    onRevertToOriginal: () -> Unit,
    onToggleVideoMode: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onStartRadio: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onDownload: () -> Unit,
    onRemoveFromCache: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenArtist: () -> Unit,
    onShowSongInfo: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenLyricsOffset: () -> Unit,
    onCopyLog: () -> Unit,
) {
    val enter = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var startNanos = -1L
        while (enter.floatValue < 1f) {
            withFrameNanos { now ->
                if (startNanos < 0L) startNanos = now
                val p = ((now - startNanos) / 240_000_000f).coerceIn(0f, 1f)
                enter.floatValue = 1f - (1f - p).pow(3)
            }
        }
    }
    val shape = RoundedCornerShape(28.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = shape,
            color = FrostedGlassMenu,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .heightIn(max = 640.dp)
                .graphicsLayer {
                    val p = enter.floatValue
                    val s = 0.90f + 0.10f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
                .shadow(
                    elevation = 28.dp,
                    shape = shape,
                    ambientColor = MidnightLyricsBase,
                    spotColor = NovaViolet.copy(alpha = 0.45f),
                )
                .animatedLiquidGlassBorder(
                    shape = shape,
                    widthDp = 1.35.dp,
                    durationSec = 4.6f,
                    alphaScale = 1.05f,
                ),
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xEE000C3B), Color(0xEE050621))
                        )
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
            ) {
                // Fila superior de 3 acciones rápidas: Me gusta • No me gusta • Compartir
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    QuickActionTile(
                        icon = if (song.liked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        label = "Me gusta",
                        tint = if (song.liked) AquaCyan else Color.White,
                        onClick = { onToggleLike(); onDismiss() },
                        testTag = "song_menu_like",
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.HeartBroken,
                        label = "No me gusta",
                        tint = if (isDisliked) Color(0xFFFF8A80) else Color.White,
                        onClick = { onDislike(); onDismiss() },
                        testTag = "song_menu_dislike",
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Share,
                        label = "Compartir",
                        tint = Color.White,
                        onClick = { onShare(); onDismiss() },
                        testTag = "song_menu_share",
                        modifier = Modifier.weight(1f),
                    )
                }

                MenuDivider()

                SongMenuItem(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = "Revertir al original",
                    onClick = { onRevertToOriginal(); onDismiss() },
                    testTag = "song_menu_revert",
                )
                SongMenuItem(
                    icon = if (isVideoMode) Icons.Rounded.MusicNote else Icons.Rounded.Videocam,
                    label = if (isVideoMode) "Convertir a audio" else "Convertir a video",
                    onClick = { onToggleVideoMode(); onDismiss() },
                    testTag = "song_menu_video",
                )

                MenuDivider()

                SongMenuItem(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    label = "Añadir a la lista",
                    onClick = { onDismiss(); onAddToPlaylist() },
                    testTag = "song_menu_add_playlist",
                )

                MenuDivider()

                SongMenuItem(
                    icon = Icons.Rounded.Radio,
                    label = "Iniciar radio",
                    onClick = { onStartRadio(); onDismiss() },
                    testTag = "song_menu_radio",
                )
                SongMenuItem(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    label = "Reproducir después",
                    onClick = { onPlayNext(); onDismiss() },
                    testTag = "song_menu_play_next",
                )
                SongMenuItem(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    label = "Agregar a la cola",
                    onClick = { onAddToQueue(); onDismiss() },
                    testTag = "song_menu_add_queue",
                )
                SongMenuItem(
                    icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    label = if (isDownloaded) "Guardada sin conexión" else "Descargar",
                    iconTint = if (isDownloaded) AquaCyan else Color.White,
                    onClick = { onDownload(); onDismiss() },
                    testTag = "song_menu_download",
                )
                SongMenuItem(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Quitar de la caché",
                    onClick = { onRemoveFromCache(); onDismiss() },
                    testTag = "song_menu_clear_cache",
                )

                MenuDivider()

                SongMenuItem(
                    icon = Icons.Rounded.Album,
                    label = "Abrir álbum",
                    subtitle = song.album,
                    onClick = { onDismiss(); onOpenAlbum() },
                    testTag = "song_menu_album",
                )
                SongMenuItem(
                    icon = Icons.Rounded.Mic,
                    label = "Abrir artista",
                    subtitle = song.artist,
                    onClick = { onDismiss(); onOpenArtist() },
                    testTag = "song_menu_artist",
                )
                SongMenuItem(
                    icon = Icons.Rounded.Info,
                    label = "Información de la canción",
                    onClick = { onDismiss(); onShowSongInfo() },
                    testTag = "song_menu_info",
                )

                MenuDivider()

                SongMenuItem(
                    icon = Icons.Rounded.Bedtime,
                    label = "Temporizador",
                    onClick = { onDismiss(); onOpenSleepTimer() },
                    testTag = "song_menu_sleep_timer",
                )
                SongMenuItem(
                    icon = Icons.Rounded.Tune,
                    label = "Lyrics offset",
                    subtitle = if (song.lyricsOffsetMs != 0) "${song.lyricsOffsetMs} ms" else null,
                    onClick = { onDismiss(); onOpenLyricsOffset() },
                    testTag = "song_menu_lyrics_offset",
                )
                SongMenuItem(
                    icon = Icons.Rounded.BugReport,
                    label = "Copiar registro",
                    onClick = { onCopyLog(); onDismiss() },
                    testTag = "song_menu_copy_log",
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SongMenuItem(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    iconTint: Color = Color.White,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(23.dp),
        )
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB6C8DC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        thickness = 0.7.dp,
        color = FrostedBorder.copy(alpha = 0.22f),
    )
}

@Composable
fun SongInfoDialog(
    song: SongEntity,
    lyrics: LyricsEntity?,
    onDismiss: () -> Unit,
) {
    val ytId = YouTubeMusicClient.extractVideoId(song.uri)
    val sourceLabel = when {
        ytId != null -> "YouTube Music (reproductor oficial)"
        song.isBuiltInSample -> "Muestra integrada WAV"
        song.uri.startsWith("http") -> "Stream autorizado"
        else -> "Archivo local"
    }
    val shape = RoundedCornerShape(26.dp)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = FrostedGlassMenu,
            modifier = Modifier
                .fillMaxWidth()
                .animatedLiquidGlassBorder(shape, widthDp = 1.3.dp, durationSec = 4.8f, alphaScale = 1.0f),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AnimatedGlowIconBadge(
                        icon = Icons.Rounded.Info,
                        sizeDp = 38.dp,
                        iconSizeDp = 20.dp,
                        tint = AquaCyanSoft,
                    )
                    Text(
                        text = "Información de la canción",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.height(4.dp))
                InfoRow("Título", song.title)
                InfoRow("Artista", song.artist)
                InfoRow("Álbum", song.album)
                InfoRow("Género", song.genre)
                InfoRow("Duración", if (song.durationMs > 0L) formatDuration(song.durationMs) else "Variable")
                InfoRow("Fuente", sourceLabel)
                InfoRow("Formato", "${song.formatLabel} • ${song.sampleRateHz / 1000.0} kHz" +
                    if (song.bitrateKbps > 0) " • ${song.bitrateKbps} kbps" else "")
                InfoRow("Reproducciones", "${song.playCount}")
                InfoRow("Letras", if (lyrics != null) "Disponibles (${lyrics.source})" else "Sin caché")
                if (song.lyricsOffsetMs != 0) InfoRow("Offset letras", "${song.lyricsOffsetMs} ms")
                if (ytId != null) InfoRow("ID de YouTube", ytId)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar", color = NeonAqua)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFB6C8DC),
            modifier = Modifier.weight(0.38f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier.weight(0.62f),
        )
    }
}

@Composable
fun LyricsOffsetDialog(
    currentOffsetMs: Int,
    onSetOffsetMs: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = FrostedGlassMenu,
            modifier = Modifier
                .fillMaxWidth()
                .animatedLiquidGlassBorder(shape, widthDp = 1.3.dp, durationSec = 4.8f, alphaScale = 1.0f),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AnimatedGlowIconBadge(
                        icon = Icons.Rounded.Tune,
                        sizeDp = 38.dp,
                        iconSizeDp = 20.dp,
                        tint = AquaCyanSoft,
                    )
                    Text(
                        text = "Lyrics offset",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                }
                Text(
                    text = "Ajusta la sincronización de las letras en milisegundos (positivo = adelantar, negativo = retrasar).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD4E2EE),
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${if (currentOffsetMs > 0) "+" else ""}$currentOffsetMs ms",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = AquaCyan,
                    )
                }
                Slider(
                    value = currentOffsetMs.toFloat(),
                    onValueChange = { onSetOffsetMs(it.toInt()) },
                    valueRange = -4000f..4000f,
                    colors = SliderDefaults.colors(
                        thumbColor = AquaCyan,
                        activeTrackColor = AquaCyan,
                        inactiveTrackColor = Color(0x33FFFFFF),
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { onSetOffsetMs((currentOffsetMs - 500).coerceIn(-4000, 4000)) }) {
                        Text("-500", color = Color.White)
                    }
                    TextButton(onClick = { onSetOffsetMs((currentOffsetMs - 100).coerceIn(-4000, 4000)) }) {
                        Text("-100", color = Color.White)
                    }
                    TextButton(onClick = { onSetOffsetMs(0) }) {
                        Text("0 ms", color = NeonAqua)
                    }
                    TextButton(onClick = { onSetOffsetMs((currentOffsetMs + 100).coerceIn(-4000, 4000)) }) {
                        Text("+100", color = Color.White)
                    }
                    TextButton(onClick = { onSetOffsetMs((currentOffsetMs + 500).coerceIn(-4000, 4000)) }) {
                        Text("+500", color = Color.White)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Listo", color = NeonAqua)
                    }
                }
            }
        }
    }
}
