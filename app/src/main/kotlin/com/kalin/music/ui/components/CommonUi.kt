package com.kalin.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kalin.music.R
import com.kalin.music.data.db.SongEntity
import com.kalin.music.ui.theme.ChromeSilver
import com.kalin.music.ui.theme.CobaltNeon
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.SubtleBlackEdge
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}

/**
 * Renders text with ambient neon cyan-blue glow and a subtle black edge stroke,
 * matching the metallic neon typography of the Kalin Music 503 logo.
 */
@Composable
fun GlowingOutlinedText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fillColor: Color = ChromeSilver,
    glowColor: Color = ElectricCyan,
    strokeColor: Color = SubtleBlackEdge,
    strokeWidthDp: Dp = 1.6.dp,
    glowRadius: Float = 16f,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val strokePx = with(LocalDensity.current) { strokeWidthDp.toPx() }
    Box(modifier = modifier) {
        // Outer ambient neon glow layer
        Text(
            text = text,
            style = style.copy(
                color = glowColor.copy(alpha = 0.0f),
                shadow = Shadow(
                    color = glowColor.copy(alpha = 0.85f),
                    offset = Offset.Zero,
                    blurRadius = glowRadius,
                ),
            ),
            maxLines = maxLines,
            overflow = overflow,
        )
        // Subtle crisp black outline border
        Text(
            text = text,
            style = style.copy(
                color = strokeColor,
                drawStyle = Stroke(
                    width = strokePx,
                    join = StrokeJoin.Round,
                ),
                shadow = null,
            ),
            maxLines = maxLines,
            overflow = overflow,
        )
        // Main crisp metallic / chrome text fill
        Text(
            text = text,
            style = style.copy(
                color = fillColor,
                shadow = Shadow(
                    color = glowColor.copy(alpha = 0.35f),
                    offset = Offset.Zero,
                    blurRadius = glowRadius * 0.45f,
                ),
            ),
            maxLines = maxLines,
            overflow = overflow,
        )
    }
}

@Composable
fun ArtworkImage(
    artworkUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    accentHex: Long = 0xFF159DEEL,
    cornerRadius: Dp = 14.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_cover_midnight)
    } else null

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        CobaltNeon.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = NeonAqua.copy(alpha = 0.55f),
            modifier = Modifier.size(24.dp),
        )
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = artworkUri,
                contentDescription = contentDescription,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun AudioFormatBadge(
    label: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accentColor.copy(alpha = 0.16f),
        modifier = modifier.border(1.dp, accentColor.copy(alpha = 0.48f), RoundedCornerShape(6.dp)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = NeonAqua,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun PlayingEqualizerBars(
    color: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.85f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    val heights = if (isPlaying) listOf(bar1, bar2, bar3) else listOf(0.35f, 0.35f, 0.35f)
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16 * frac).dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(NeonAqua, color))),
            )
        }
    }
}

@Composable
fun SongRow(
    song: SongEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    showAudioBadge: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier,
    extraMenuActionLabel: String? = null,
    onExtraMenuAction: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val rowBg = if (isCurrent) {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                CobaltNeon.copy(alpha = 0.12f),
            )
        )
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .then(
                if (isCurrent) {
                    Modifier.border(
                        1.dp,
                        NeonAqua.copy(alpha = 0.4f),
                        RoundedCornerShape(16.dp),
                    )
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("song_row_${song.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            ArtworkImage(
                artworkUri = song.artworkUri,
                contentDescription = song.title,
                accentHex = song.accentHex,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        1.dp,
                        if (isCurrent) NeonAqua.copy(alpha = 0.7f) else Color(0x283CC1E7),
                        RoundedCornerShape(12.dp),
                    ),
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.52f)),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayingEqualizerBars(color = MaterialTheme.colorScheme.primary, isPlaying = isPlaying)
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (isCurrent) {
                GlowingOutlinedText(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    fillColor = NeonAqua,
                    glowColor = ElectricCyan,
                    strokeWidthDp = 1.1.dp,
                    glowRadius = 10f,
                )
            } else {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 1f), blurRadius = 2f)
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showAudioBadge) {
                    AudioFormatBadge(label = song.formatLabel)
                }
                Text(
                    text = "${song.artist} • ${formatDuration(song.durationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailingContent != null) {
            trailingContent()
        } else {
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.testTag("like_song_${song.id}"),
            ) {
                Icon(
                    imageVector = if (song.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (song.liked) "Unlike ${song.title}" else "Like ${song.title}",
                    tint = if (song.liked) NeonAqua else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options for ${song.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Play now") },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Play next") },
                        leadingIcon = { Icon(Icons.Rounded.QueueMusic, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onPlayNext()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Add to playlist") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        },
                    )
                    if (extraMenuActionLabel != null && onExtraMenuAction != null) {
                        DropdownMenuItem(
                            text = { Text(extraMenuActionLabel) },
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onExtraMenuAction()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlowingOutlinedText(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fillColor = ChromeSilver,
            glowColor = ElectricCyan,
            strokeWidthDp = 1.4.dp,
            glowRadius = 12f,
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlowingOutlinedText(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fillColor = NeonAqua,
                    glowColor = ElectricCyan,
                    strokeWidthDp = 0.9.dp,
                    glowRadius = 8f,
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.MusicNote,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    .border(1.dp, NeonAqua.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeonAqua,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            GlowingOutlinedText(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fillColor = ChromeSilver,
                glowColor = ElectricCyan,
                strokeWidthDp = 1.2.dp,
                glowRadius = 10f,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                androidx.compose.material3.Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}
