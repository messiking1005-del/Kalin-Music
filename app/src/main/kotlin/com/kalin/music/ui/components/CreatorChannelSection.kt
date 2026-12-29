package com.kalin.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kalin.music.R
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.online.YouTubeChannelInfo
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlass
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple

@Composable
fun CreatorChannelSection(
    channel: YouTubeChannelInfo,
    isLoading: Boolean,
    error: String?,
    playback: PlaybackUiState,
    showAudioBadges: Boolean,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onPlayAll: (List<SongEntity>, Boolean) -> Unit,
    onOpenChannel: (String) -> Unit,
    onSubscribe: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(24.dp)
    val cardInteraction = remember { MutableInteractionSource() }
    val cardPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (cardPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
        label = "creator_card_scale",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionHeader(
            title = "Tu canal de YouTube",
            actionLabel = "Ver canal",
            onAction = { onOpenChannel(channel.channelUrl) },
        )

        // Tarjeta de perfil estilo Liquid Glass (AQUA NOVA – MIDNIGHT)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .scale(cardScale)
                .clip(cardShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xD9000C3B),
                            Color(0xA629004A),
                            Color(0x99004558),
                        )
                    )
                )
                .animatedLiquidGlassBorder(
                    shape = cardShape,
                    widthDp = 1.4.dp,
                    durationSec = 5.4f,
                    alphaScale = 1.0f,
                )
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = { onOpenChannel(channel.channelUrl) },
                )
                .padding(16.dp)
                .testTag("creator_channel_card"),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(modifier = Modifier.size(64.dp)) {
                        AsyncImage(
                            model = channel.avatarUrl ?: R.drawable.img_kalin_logo,
                            contentDescription = "Foto del canal ${channel.name}",
                            placeholder = painterResource(R.drawable.img_kalin_logo),
                            error = painterResource(R.drawable.img_kalin_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(2.dp, ElectricCyan.copy(alpha = 0.85f), CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(AquaAbyss)
                                .border(1.2.dp, NeonPurple, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Canal oficial",
                                tint = NeonAqua,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = channel.handle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonAqua,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val statsLine = buildList {
                            channel.subscriberText?.takeIf { it.isNotBlank() }?.let { add(it) }
                            channel.videoCountText?.takeIf { it.isNotBlank() }?.let { add(it) }
                        }.joinToString(" • ").ifBlank {
                            if (channel.videos.isNotEmpty()) "${channel.videos.size} canciones listas para reproducir"
                            else "Canal oficial en YouTube"
                        }
                        Text(
                            text = statsLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD4E2EE),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            if (channel.videos.isNotEmpty()) {
                                onPlayAll(channel.videos, false)
                            } else {
                                onOpenChannel(channel.channelUrl)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = AquaAbyss,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.2.dp, ElectricCyan.copy(alpha = 0.65f), CircleShape)
                            .testTag("creator_channel_play_button"),
                    ) {
                        Icon(
                            imageVector = if (channel.videos.isNotEmpty()) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (channel.videos.isNotEmpty()) "Escuchar canal" else "Abrir canal",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = { onSubscribe(channel.subscribeUrl) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0x38B000D8),
                            contentColor = Color.White,
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, NeonPurple.copy(alpha = 0.85f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("creator_channel_subscribe_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Suscribirse",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Lista horizontal de canciones subidas al canal
        when {
            isLoading && channel.videos.isEmpty() -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.4.dp,
                        color = ElectricCyan,
                    )
                    Text(
                        text = "Cargando tus canciones de ${channel.name}...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD4E2EE),
                    )
                }
            }

            error != null && channel.videos.isEmpty() -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = FrostedGlass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(1.dp, FrostedBorder.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "No se pudieron cargar las subidas del canal.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE5FCFF),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                        )
                        OutlinedButton(onClick = onRetry) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Reintentar", color = Color.White)
                        }
                    }
                }
            }

            channel.videos.isNotEmpty() -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(channel.videos, key = { "creator_${it.id}" }) { song ->
                        val isCurrent = playback.currentSong?.id == song.id
                        Column(
                            modifier = Modifier
                                .width(196.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onPlaySong(song, channel.videos) }
                                .testTag("creator_video_${song.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp),
                            ) {
                                ArtworkImage(
                                    artworkUri = song.artworkUri,
                                    contentDescription = song.title,
                                    accentHex = song.accentHex,
                                    cornerRadius = 16.dp,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(
                                            width = if (isCurrent) 2.2.dp else 1.dp,
                                            color = if (isCurrent) ElectricCyan else FrostedBorder.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(16.dp),
                                        ),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color(0x99000519))
                                            )
                                        )
                                )
                                if (showAudioBadges) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    ) {
                                        AudioFormatBadge(label = "CANAL")
                                    }
                                }
                                if (isCurrent && playback.isPlaying) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(ElectricCyan),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = "Reproduciendo",
                                            tint = AquaAbyss,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x99000519))
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Reproducir ${song.title}",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCurrent) NeonAqua else Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (song.durationMs > 0L) formatDuration(song.durationMs) else channel.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD4E2EE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
