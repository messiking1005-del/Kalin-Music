package com.kalin.music.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.ui.theme.AquaAbyss
import com.kalin.music.ui.theme.AquaBrightGlow
import com.kalin.music.ui.theme.AquaDeepTop
import com.kalin.music.ui.theme.AquaMidTeal
import com.kalin.music.ui.theme.AquaOceanBottom
import com.kalin.music.ui.theme.ChromeSilver
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlass
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple
import com.kalin.music.ui.theme.SubtleBlackEdge
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}

val LocalGlowIntensity = compositionLocalOf { 0.72f }
val LocalTextOutlineEnabled = compositionLocalOf { true }

/**
 * Fondo turquesa oceánico animado compartido por TODAS las pantallas de la app,
 * fiel a los colores luminosos y respiración ambiental de la imagen de referencia.
 */
@Composable
fun AnimatedAquaBackground(
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    val glowStrength = LocalGlowIntensity.current.coerceIn(0f, 1f)
    val darker = themeMode == ThemeMode.PURE_BLACK
    val transition = rememberInfiniteTransition(label = "aqua_bg")

    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aqua_drift",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "aqua_pulse",
    )

    val topCol = if (darker) Color(0xFF073B47) else AquaDeepTop
    val midCol = if (darker) Color(0xFF0A6674) else AquaMidTeal
    val botCol = if (darker) AquaAbyss else AquaOceanBottom
    val brightAqua = if (darker) Color(0xFF0FB5B8) else AquaBrightGlow

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val angle = drift * 2f * PI.toFloat()

        // Base degradada océano turquesa
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to topCol,
                    0.42f to midCol,
                    0.78f to AquaOceanBottom,
                    1.0f to botCol,
                ),
            ),
        )

        val orbScale = (0.45f + 0.55f * glowStrength) * pulse

        // Resplandor central turquesa vibrante (como detrás de la carátula en la imagen)
        val c1 = Offset(
            x = w * (0.5f + 0.14f * cos(angle)),
            y = h * (0.34f + 0.08f * sin(angle)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    brightAqua.copy(alpha = (0.52f * orbScale).coerceAtMost(0.72f)),
                    midCol.copy(alpha = 0.22f * glowStrength),
                    Color.Transparent,
                ),
                center = c1,
                radius = w * 0.92f * orbScale,
            ),
            center = c1,
            radius = w * 0.92f * orbScale,
        )

        // Brillo lateral izquierdo agua marina
        val c2 = Offset(
            x = w * (0.14f + 0.12f * sin(angle * 0.8f)),
            y = h * (0.58f + 0.10f * cos(angle * 0.8f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF28EFEA).copy(alpha = 0.34f * glowStrength),
                    Color.Transparent,
                ),
                center = c2,
                radius = w * 0.72f,
            ),
            center = c2,
            radius = w * 0.72f,
        )

        // Toque sutil violeta/cian en la zona inferior (eco del botón neon)
        val c3 = Offset(
            x = w * (0.52f + 0.18f * sin(angle + 1.4f)),
            y = h * (0.86f + 0.05f * cos(angle)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NeonPurple.copy(alpha = 0.16f * glowStrength),
                    ElectricCyan.copy(alpha = 0.18f * glowStrength),
                    Color.Transparent,
                ),
                center = c3,
                radius = w * 0.68f,
            ),
            center = c3,
            radius = w * 0.68f,
        )

        // Partículas luminosas flotando suavemente para que el fondo se sienta vivo
        if (glowStrength > 0.05f) {
            for (i in 0 until 12) {
                val seed = i * 1.37f
                val progress = (drift + i / 12f) % 1f
                val px = w * (0.08f + ((i * 29) % 84) / 100f + 0.04f * sin(angle + seed))
                val py = h * (1.05f - progress * 1.15f)
                val alpha = sin(progress * PI).toFloat().coerceIn(0f, 1f) * 0.28f * glowStrength
                val radius = (3f + (i % 4) * 2.5f) * (0.85f + 0.25f * pulse)
                val particleColor = when (i % 3) {
                    0 -> Color.White
                    1 -> brightAqua
                    else -> Color(0xFFC4B5FD)
                }
                drawCircle(
                    color = particleColor.copy(alpha = alpha),
                    radius = radius.dp.toPx(),
                    center = Offset(px, py),
                )
            }
        }
    }
}

/**
 * Botón circular con efecto de vidrio esmerilado y animación elástica al presionar.
 */
@Composable
fun AnimatedGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 46.dp,
    iconSizeDp: Dp = 24.dp,
    tint: Color = Color.White,
    containerColor: Color = Color(0x36FFFFFF),
    borderColor: Color = FrostedBorder,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "glass_btn_scale",
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(containerColor)
                .border(1.1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSizeDp),
            )
        }
    }
}

/**
 * Texto nítido con borde negro sutil y brillo ambiental suave, idéntico a la imagen.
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
    glowRadius: Float = 12f,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val glowStrength = LocalGlowIntensity.current.coerceIn(0f, 1f)
    val outlineEnabled = LocalTextOutlineEnabled.current
    val strokePx = with(LocalDensity.current) { strokeWidthDp.toPx() }
    val scaledGlowRadius = (glowRadius * (glowStrength / 0.72f)).coerceAtLeast(0.5f)
    val outerGlowAlpha = (0.55f * glowStrength).coerceIn(0f, 0.8f)

    Box(modifier = modifier) {
        if (glowStrength > 0.02f) {
            Text(
                text = text,
                style = style.copy(
                    color = glowColor.copy(alpha = 0f),
                    shadow = Shadow(
                        color = glowColor.copy(alpha = outerGlowAlpha),
                        offset = Offset.Zero,
                        blurRadius = scaledGlowRadius,
                    ),
                ),
                maxLines = maxLines,
                overflow = overflow,
            )
        }
        if (outlineEnabled) {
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
        }
        Text(
            text = text,
            style = style.copy(
                color = fillColor,
                shadow = if (glowStrength > 0.02f) {
                    Shadow(
                        color = Color(0x66021E26),
                        offset = Offset(0f, 1.5f),
                        blurRadius = (scaledGlowRadius * 0.45f).coerceAtLeast(1f),
                    )
                } else null,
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
    accentHex: Long = 0xFF15D8D6L,
    cornerRadius: Dp = 16.dp,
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
                        Color(0xFF16A6B2).copy(alpha = 0.72f),
                        Color(0xFF063B47),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = NeonAqua.copy(alpha = 0.7f),
            modifier = Modifier.size(26.dp),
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
    accentColor: Color = NeonAqua,
) {
    Surface(
        shape = CircleShape,
        color = Color(0x3D04333E),
        modifier = modifier.border(1.dp, FrostedBorder.copy(alpha = 0.75f), CircleShape),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
                    .background(Brush.verticalGradient(listOf(Color.White, color))),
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "song_row_scale",
    )

    val rowBg = if (isCurrent) {
        Brush.horizontalGradient(
            listOf(
                Color(0x5215D8D6),
                Color(0x36064A59),
            )
        )
    } else {
        Brush.horizontalGradient(listOf(FrostedGlass.copy(alpha = 0.25f), FrostedGlass.copy(alpha = 0.14f)))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(rowBg)
            .border(
                width = if (isCurrent) 1.2.dp else 0.7.dp,
                color = if (isCurrent) NeonAqua.copy(alpha = 0.85f) else FrostedBorder.copy(alpha = 0.25f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("song_row_${song.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            ArtworkImage(
                artworkUri = song.artworkUri,
                contentDescription = song.title,
                accentHex = song.accentHex,
                cornerRadius = 13.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        1.dp,
                        if (isCurrent) Color.White.copy(alpha = 0.8f) else FrostedBorder.copy(alpha = 0.35f),
                        RoundedCornerShape(13.dp),
                    ),
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0x8803222A)),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayingEqualizerBars(color = NeonAqua, isPlaying = isPlaying)
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (isCurrent) {
                GlowingOutlinedText(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    fillColor = Color.White,
                    glowColor = NeonAqua,
                    strokeWidthDp = 1.2.dp,
                    glowRadius = 10f,
                )
            } else {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(color = Color(0xAA021C22), offset = Offset(0f, 1f), blurRadius = 3f)
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(3.dp))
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
                    color = Color(0xFFD9F7FA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailingContent != null) {
            trailingContent()
        } else {
            val heartScale by animateFloatAsState(
                targetValue = if (song.liked) 1.15f else 1f,
                animationSpec = spring(dampingRatio = 0.4f, stiffness = 500f),
                label = "row_heart",
            )
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.testTag("like_song_${song.id}"),
            ) {
                Icon(
                    imageVector = if (song.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (song.liked) "Quitar de favoritos ${song.title}" else "Agregar a favoritos ${song.title}",
                    tint = if (song.liked) Color.White else Color(0xCCD5F3F7),
                    modifier = Modifier.size(21.dp).scale(heartScale),
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Más opciones para ${song.title}",
                        tint = Color(0xFFD5F3F7),
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(Color(0xF008414E)),
                ) {
                    DropdownMenuItem(
                        text = { Text("Reproducir ahora", color = Color.White) },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = NeonAqua) },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Reproducir siguiente", color = Color.White) },
                        leadingIcon = { Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = NeonAqua) },
                        onClick = {
                            menuExpanded = false
                            onPlayNext()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Agregar a playlist", color = Color.White) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = NeonAqua) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        },
                    )
                    if (extraMenuActionLabel != null && onExtraMenuAction != null) {
                        DropdownMenuItem(
                            text = { Text(extraMenuActionLabel, color = Color.White) },
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = NeonAqua) },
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
            fillColor = Color.White,
            glowColor = ElectricCyan,
            strokeWidthDp = 1.4.dp,
            glowRadius = 10f,
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x2EFFFFFF))
                    .border(0.9.dp, FrostedBorder.copy(alpha = 0.55f), CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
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
    icon: ImageVector = Icons.Rounded.MusicNote,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = FrostedGlass,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, FrostedBorder.copy(alpha = 0.6f), RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0x36FFFFFF))
                    .border(1.dp, FrostedBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            GlowingOutlinedText(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fillColor = Color.White,
                glowColor = ElectricCyan,
                strokeWidthDp = 1.3.dp,
                glowRadius = 9f,
                maxLines = 2,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD9F7FA),
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xCCFFFFFF),
                        contentColor = AquaAbyss,
                    ),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
