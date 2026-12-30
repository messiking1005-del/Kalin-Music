package com.kalin.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalin.music.data.db.SongEntity
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.animatedLiquidGlassBorder
import com.kalin.music.ui.components.formatDuration
import com.kalin.music.ui.theme.LocalArtworkPalette
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.SteelSilver

/**
 * Modo conducción: pantalla limpia de alto contraste con botones gigantes
 * para controlar la música sin distracciones ni menús complejos.
 */
@Composable
fun DriveModeOverlay(
    playback: PlaybackUiState,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: (SongEntity) -> Unit,
) {
    val song = playback.currentSong ?: return
    val palette = LocalArtworkPalette.current
    val duration = playback.durationMs.coerceAtLeast(1L)
    val progress = (playback.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val playScale by animateFloatAsState(
        targetValue = if (playback.isPlaying) 1.03f else 0.98f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 360f),
        label = "drive_play_scale",
    )

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.deepPrimary.copy(alpha = 0.98f),
                        MidnightLyricsBase,
                        palette.deepSecondary.copy(alpha = 0.98f),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("drive_mode_overlay"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Encabezado con indicador y botón grande de salir
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x40FFFFFF),
                    modifier = Modifier.border(1.dp, palette.softSecondary.copy(alpha = 0.5f), CircleShape),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = palette.softSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Modo conducción",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0x55FFFFFF),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("drive_mode_exit_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Salir", tint = Color.White, modifier = Modifier.size(20.dp))
                        Text("Salir", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
            }

            // Portada grande + título/artista de alto contraste
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ArtworkImage(
                    artworkUri = song.artworkUri,
                    contentDescription = song.title,
                    accentHex = song.accentHex,
                    cornerRadius = 28.dp,
                    modifier = Modifier
                        .size(220.dp)
                        .animatedLiquidGlassBorder(RoundedCornerShape(28.dp), widthDp = 2.dp, durationSec = 6f, alphaScale = 1.0f),
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
                    color = SteelSilver,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Progreso simple + controles gigantes
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = palette.softSecondary,
                    trackColor = Color(0x38FFFFFF),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatDuration(playback.positionMs), style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(formatDuration(playback.durationMs), style = MaterialTheme.typography.titleMedium, color = SteelSilver)
                }

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x3DFFFFFF),
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, palette.softSecondary.copy(alpha = 0.55f), CircleShape)
                            .clickable(onClick = onPrevious)
                            .testTag("drive_prev_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = "Anterior",
                                tint = Color.White,
                                modifier = Modifier.size(48.dp),
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = palette.secondary,
                        modifier = Modifier
                            .size(108.dp)
                            .scale(playScale)
                            .clip(CircleShape)
                            .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                            .clickable(onClick = onTogglePlay)
                            .testTag("drive_play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (playback.isResolvingStream) {
                                CircularProgressIndicator(
                                    color = MidnightLyricsBase,
                                    strokeWidth = 4.dp,
                                    modifier = Modifier.size(44.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "Pausar" else "Reproducir",
                                    tint = MidnightLyricsBase,
                                    modifier = Modifier.size(62.dp),
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0x3DFFFFFF),
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, palette.softSecondary.copy(alpha = 0.55f), CircleShape)
                            .clickable(onClick = onNext)
                            .testTag("drive_next_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "Siguiente",
                                tint = Color.White,
                                modifier = Modifier.size(48.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Botón grande de Favorita
                Surface(
                    shape = CircleShape,
                    color = if (song.liked) palette.primary.copy(alpha = 0.55f) else Color(0x2DFFFFFF),
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(
                            1.2.dp,
                            if (song.liked) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.35f),
                            CircleShape,
                        )
                        .clickable { onToggleLike(song) }
                        .testTag("drive_like_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (song.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (song.liked) "En favoritos" else "Marcar favorita",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
