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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanDeep
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.ChromeSilver
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlass
import com.kalin.music.ui.theme.FrostedGlassMenu
import com.kalin.music.ui.theme.LiquidGlassBorderBrush
import com.kalin.music.ui.theme.MidnightBlue
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletSoft
import com.kalin.music.ui.theme.SteelSilver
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
 * Wrapper compatible que renderiza el sistema oficial Liquid Glass AQUA NOVA – MIDNIGHT.
 */
@Composable
fun AnimatedAquaBackground(
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
    mode: LiquidGlassMode = LiquidGlassMode.AMBIENT,
) {
    LiquidGlassBackground(
        themeMode = themeMode,
        mode = mode,
        modifier = modifier,
    )
}

/**
 * Ángulo continuo (0..360°) leído desde el reloj global withFrameNanos.
 * Mantenido por compatibilidad con otros archivos.
 */
@Composable
fun rememberNeonRingAngle(durationMs: Int = 5500, label: String = "neon_ring_angle"): Float {
    val clock = LocalAmbientClock.current
    return clockAngleDeg(clock.value, durationMs / 1000f)
}

/**
 * Pulso suave de respiración leído desde el reloj global withFrameNanos.
 */
@Composable
fun rememberAmbientPulse(
    minValue: Float = 0.92f,
    maxValue: Float = 1.08f,
    durationMs: Int = 2800,
    label: String = "ambient_pulse",
): Float {
    val clock = LocalAmbientClock.current
    return clockPulse(clock.value, minValue, maxValue, durationMs / 1000f)
}

/**
 * Borde luminoso Liquid Glass dinámico (preferir Modifier.animatedLiquidGlassBorder para
 * renderizado 100% en fase de dibujo sin recomposiciones).
 */
@Composable
fun rememberLiquidGlassBorderBrush(
    durationMs: Int = 5400,
    alphaScale: Float = 1f,
): Brush {
    val clock = LocalAmbientClock.current
    val angle = clockAngleDeg(clock.value, durationMs / 1000f)
    val rad = angle * (PI.toFloat() / 180f)
    val sx = 180f + 180f * cos(rad)
    val sy = 140f + 160f * sin(rad)
    val ex = 420f - 180f * cos(rad)
    val ey = 320f - 160f * sin(rad)
    val a = alphaScale.coerceIn(0.25f, 1.3f)
    return Brush.linearGradient(
        colors = listOf(
            AquaCyanSoft.copy(alpha = (0.85f * a).coerceAtMost(1f)),
            Color.White.copy(alpha = (0.52f * a).coerceAtMost(0.9f)),
            NovaVioletSoft.copy(alpha = (0.86f * a).coerceAtMost(1f)),
            AquaCyan.copy(alpha = (0.80f * a).coerceAtMost(1f)),
        ),
        start = Offset(sx, sy),
        end = Offset(ex, ey),
    )
}

/**
 * Botón circular Liquid Glass con anillo giratorio Nova Violet ↔ Aqua Cyan
 * (estilo coordinado con el botón de Play) y rebote elástico al presionar.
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
    containerColor: Color = Color(0x66000A30),
    borderColor: Color = FrostedBorder,
    active: Boolean = false,
    ringDurationMs: Int = 5200,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else if (active) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
        label = "glass_btn_scale",
    )
    val clock = LocalAmbientClock.current
    val artworkPalette = com.kalin.music.ui.theme.LocalArtworkPalette.current
    val durSec = (if (active) ringDurationMs * 0.65f else ringDurationMs.toFloat()) / 1000f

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
        Canvas(modifier = Modifier.size(sizeDp + 8.dp)) {
            val t = clock.value
            val ringDeg = clockAngleDeg(t, durSec)
            val haloPulse = clockPulse(t, if (active) 0.88f else 0.92f, if (active) 1.14f else 1.06f, if (active) 1.9f else 2.8f)
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val cyanGlow = androidx.compose.ui.graphics.lerp(AquaCyan, artworkPalette.secondary, 0.45f)
            val violetGlow = androidx.compose.ui.graphics.lerp(NovaViolet, artworkPalette.primary, 0.45f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (active) cyanGlow else violetGlow).copy(alpha = if (active) 0.44f else 0.28f),
                        (if (active) violetGlow else cyanGlow).copy(alpha = if (active) 0.24f else 0.16f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r * haloPulse,
                ),
                center = center,
                radius = r * haloPulse,
            )
            // Núcleo translúcido cristalino con gradiente diagonal holográfico
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        containerColor.copy(alpha = 0.68f),
                        cyanGlow.copy(alpha = 0.14f),
                        violetGlow.copy(alpha = 0.16f),
                    ),
                    start = Offset(center.x - r, center.y - r),
                    end = Offset(center.x + r, center.y + r),
                ),
                radius = r - 3.dp.toPx(),
                center = center,
            )
            // Reflejo blanco interior superior (inset glass sheen)
            drawCircle(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.48f),
                        0.45f to Color.Transparent,
                        1.0f to AquaCyanSoft.copy(alpha = 0.20f),
                    ),
                    startY = center.y - r + 3.dp.toPx(),
                    endY = center.y + r - 3.dp.toPx(),
                ),
                radius = r - 4.2.dp.toPx(),
                center = center,
                style = Stroke(width = 1.0.dp.toPx()),
            )
            rotate(degrees = ringDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to NovaVioletSoft.copy(alpha = if (active) 1f else 0.84f),
                            0.28f to violetGlow.copy(alpha = if (active) 0.96f else 0.68f),
                            0.55f to cyanGlow.copy(alpha = if (active) 1f else 0.88f),
                            0.82f to AquaCyanSoft.copy(alpha = if (active) 0.96f else 0.80f),
                            1.0f to NovaVioletSoft.copy(alpha = if (active) 1f else 0.84f),
                        ),
                        center = center,
                    ),
                    radius = r - 3.dp.toPx(),
                    center = center,
                    style = Stroke(width = if (active) 2.2.dp.toPx() else 1.6.dp.toPx()),
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSizeDp)
                .graphicsLayer {
                    val iconPulse = clockPulse(clock.value, 0.95f, if (active) 1.09f else 1.03f, 2.4f)
                    scaleX = iconPulse
                    scaleY = iconPulse
                },
        )
    }
}

/**
 * Emblema circular con anillo giratorio para iconos decorativos y encabezados de tarjetas.
 */
@Composable
fun AnimatedGlowIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 36.dp,
    iconSizeDp: Dp = 19.dp,
    tint: Color = AquaCyanSoft,
) {
    val clock = LocalAmbientClock.current

    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = clock.value
            val ringDeg = clockAngleDeg(t, 5.6f)
            val pulse = clockPulse(t, 0.90f, 1.10f, 2.6f)
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AquaCyan.copy(alpha = 0.34f),
                        NovaViolet.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r * pulse,
                ),
                center = center,
                radius = r * pulse,
            )
            drawCircle(
                color = Color(0x78000A30),
                radius = r - 2.dp.toPx(),
                center = center,
            )
            rotate(degrees = ringDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(NovaVioletSoft, AquaCyan, NovaViolet, AquaCyanSoft, NovaVioletSoft),
                        center = center,
                    ),
                    radius = r - 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(iconSizeDp)
                .graphicsLayer {
                    val p = clockPulse(clock.value, 0.94f, 1.06f, 2.6f)
                    scaleX = p
                    scaleY = p
                },
        )
    }
}

/**
 * IconButton animado con halo giratorio discreto continuo y rebote elástico al tocar.
 */
@Composable
fun AnimatedGlowIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.80f
            active -> 1.12f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "glow_icon_btn_scale",
    )
    val clock = LocalAmbientClock.current

    Box(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(38.dp)) {
            val t = clock.value
            val ringDeg = clockAngleDeg(t, if (active) 3.8f else 6.4f)
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            if (active || pressed) {
                val p = clockPulse(t, 0.90f, 1.12f, 2.0f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(AquaCyan.copy(alpha = 0.34f), NovaViolet.copy(alpha = 0.20f), Color.Transparent),
                        center = center,
                        radius = r * p,
                    ),
                    center = center,
                    radius = r * p,
                )
            }
            rotate(degrees = ringDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            AquaCyan.copy(alpha = if (active || pressed) 0.95f else 0.46f),
                            NovaVioletSoft.copy(alpha = if (active || pressed) 0.90f else 0.38f),
                            Color.Transparent,
                            AquaCyanSoft.copy(alpha = if (active || pressed) 0.90f else 0.40f),
                            AquaCyan.copy(alpha = if (active || pressed) 0.95f else 0.46f),
                        ),
                        center = center,
                    ),
                    radius = r - 1.5.dp.toPx(),
                    style = Stroke(width = if (active || pressed) 1.75.dp.toPx() else 1.15.dp.toPx()),
                )
            }
        }
        content()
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
    accentHex: Long = 0xFF00C9C9L,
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
                        AquaCyanDeep.copy(alpha = 0.68f),
                        MidnightBlue,
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = AquaCyanSoft.copy(alpha = 0.72f),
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
        color = Color(0x70000A30),
        modifier = modifier.animatedLiquidGlassBorder(CircleShape, widthDp = 1.0.dp, durationSec = 5.2f, alphaScale = 0.85f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = SteelSilver,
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
    val clock = LocalAmbientClock.current
    Canvas(
        modifier = modifier
            .width(16.dp)
            .height(16.dp),
    ) {
        val t = clock.value
        val barW = 3.dp.toPx()
        val gap = (size.width - barW * 3f) / 2f
        val fracs = if (isPlaying) {
            listOf(
                0.28f + 0.72f * (0.5f + 0.5f * sin(t * 7.2f)),
                0.25f + 0.75f * (0.5f + 0.5f * sin(t * 9.1f + 1.8f)),
                0.28f + 0.70f * (0.5f + 0.5f * sin(t * 6.3f + 3.4f)),
            )
        } else {
            listOf(0.35f, 0.35f, 0.35f)
        }
        fracs.forEachIndexed { idx, frac ->
            val bh = size.height * frac
            val x = idx * (barW + gap)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color.White, color)),
                topLeft = Offset(x, size.height - bh),
                size = androidx.compose.ui.geometry.Size(barW, bh),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "song_row_scale",
    )

    val rowBg = if (isCurrent) {
        Brush.horizontalGradient(
            listOf(
                AquaCyan.copy(alpha = 0.22f),
                NovaViolet.copy(alpha = 0.14f),
                MidnightBlue.copy(alpha = 0.45f),
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                MidnightBlue.copy(alpha = 0.36f),
                MidnightLyricsBase.copy(alpha = 0.26f),
            )
        )
    }

    val rowShape = RoundedCornerShape(18.dp)
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { totalDistance -> totalDistance * 0.28f },
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlayNext()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleLike()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.fillMaxWidth(),
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isRight = direction == SwipeToDismissBoxValue.StartToEnd
            val isLeft = direction == SwipeToDismissBoxValue.EndToStart
            val bgColor = when {
                isRight -> AquaCyan.copy(alpha = 0.28f)
                isLeft -> NovaViolet.copy(alpha = 0.30f)
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(rowShape)
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isRight) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                if (isRight) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueueMusic,
                            contentDescription = "Reproducir después",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "Siguiente",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                } else if (isLeft) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (song.liked) "Quitar" else "Favorita",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        Icon(
                            imageVector = if (song.liked) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite,
                            contentDescription = "Favorita",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale)
                .clip(rowShape)
                .background(rowBg)
                .glassMeshFinish(
                    shape = rowShape,
                    cornerRadiusDp = 18.dp,
                    highlightAlpha = if (isCurrent) 0.16f else 0.09f,
                    rimAlpha = if (isCurrent) 0.34f else 0.18f,
                )
            .then(
                if (isCurrent) {
                    Modifier.animatedLiquidGlassBorder(rowShape, widthDp = 1.35.dp, durationSec = 4.6f, alphaScale = 1.05f)
                } else {
                    Modifier.border(
                        width = 0.75.dp,
                        brush = Brush.horizontalGradient(listOf(FrostedBorder.copy(alpha = 0.30f), NovaVioletSoft.copy(alpha = 0.18f))),
                        shape = rowShape,
                    )
                }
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
                        0.9.dp,
                        if (isCurrent) AquaCyanSoft.copy(alpha = 0.75f) else FrostedBorder.copy(alpha = 0.28f),
                        RoundedCornerShape(13.dp),
                    ),
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(13.dp))
                        .background(MidnightLyricsBase.copy(alpha = 0.62f)),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayingEqualizerBars(color = AquaCyan, isPlaying = isPlaying)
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
                    glowColor = AquaCyan,
                    strokeWidthDp = 1.0.dp,
                    glowRadius = 8f,
                )
            } else {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(color = MidnightLyricsBase.copy(alpha = 0.7f), offset = Offset(0f, 1f), blurRadius = 3f)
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
                    color = SteelSilver,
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
                animationSpec = spring(dampingRatio = 0.42f, stiffness = 480f),
                label = "row_heart",
            )
            AnimatedGlowIconButton(
                onClick = onToggleLike,
                active = song.liked,
                modifier = Modifier.testTag("like_song_${song.id}"),
            ) {
                Icon(
                    imageVector = if (song.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (song.liked) "Quitar de favoritos ${song.title}" else "Agregar a favoritos ${song.title}",
                    tint = if (song.liked) AquaCyanSoft else SteelSilver.copy(alpha = 0.85f),
                    modifier = Modifier.size(21.dp).scale(heartScale),
                )
            }
            Box {
                AnimatedGlowIconButton(
                    onClick = { menuExpanded = true },
                    active = menuExpanded,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Más opciones para ${song.title}",
                        tint = if (menuExpanded) AquaCyanSoft else SteelSilver,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .kalinLiquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tier = LiquidGlassTier.HERO,
                            tintColor = FrostedGlassMenu.copy(alpha = 0.78f),
                            elevation = 16.dp,
                        ),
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
    val cardShape = RoundedCornerShape(24.dp)
    KalinLiquidGlass(
        shape = cardShape,
        tier = LiquidGlassTier.CARD,
        elevation = 8.dp,
        rimAlpha = 0.96f,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedGlowIconBadge(
                icon = icon,
                sizeDp = 62.dp,
                iconSizeDp = 30.dp,
                tint = Color.White,
            )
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
                color = SteelSilver,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = MidnightLyricsBase,
                    ),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
