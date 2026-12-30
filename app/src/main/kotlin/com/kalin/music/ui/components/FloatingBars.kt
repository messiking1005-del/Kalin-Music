package com.kalin.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlassPill
import com.kalin.music.ui.theme.LiquidGlassBorderBrush
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletSoft
import com.kalin.music.ui.theme.SteelSilver

enum class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Inicio", Icons.Rounded.Home, Icons.Outlined.Home),
    SEARCH("search", "Buscar", Icons.Rounded.Search, Icons.Outlined.Search),
    LIBRARY("library", "Biblioteca", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    SETTINGS("settings", "Ajustes", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

@Composable
fun FloatingMiniPlayer(
    playback: PlaybackUiState,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playback.currentSong ?: return
    val progress = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val playInteraction = remember { MutableInteractionSource() }
    val playPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (playPressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "mini_play_scale",
    )

    val heartScale by animateFloatAsState(
        targetValue = if (song.liked) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 520f),
        label = "mini_heart_scale",
    )

    val clock = LocalAmbientClock.current
    val miniShape = RoundedCornerShape(24.dp)

    Surface(
        shape = miniShape,
        color = FrostedGlassPill,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(16.dp, miniShape, ambientColor = MidnightLyricsBase, spotColor = NovaViolet.copy(alpha = 0.55f))
            .glassMeshFinish(
                shape = miniShape,
                cornerRadiusDp = 24.dp,
                highlightAlpha = 0.15f,
                rimAlpha = 0.34f,
            )
            .animatedLiquidGlassBorder(
                shape = miniShape,
                widthDp = 1.35.dp,
                durationSec = 4.8f,
                alphaScale = 1.05f,
            )
            .clip(miniShape)
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(start = 10.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(
                    artworkUri = song.artworkUri,
                    contentDescription = song.title,
                    accentHex = song.accentHex,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .size(46.dp)
                        .animatedLiquidGlassBorder(RoundedCornerShape(14.dp), widthDp = 1.1.dp, durationSec = 5.4f, alphaScale = 0.9f),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    GlowingOutlinedText(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fillColor = Color.White,
                        glowColor = AquaCyan,
                        strokeWidthDp = 1.0.dp,
                        glowRadius = 7f,
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AnimatedGlowIconButton(
                    onClick = onToggleLike,
                    active = song.liked,
                    modifier = Modifier.testTag("mini_player_like"),
                ) {
                    Icon(
                        imageVector = if (song.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (song.liked) "Quitar de favoritos" else "Agregar a favoritos",
                        tint = if (song.liked) AquaCyanSoft else SteelSilver,
                        modifier = Modifier.size(22.dp).scale(heartScale),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .scale(playScale)
                        .clickable(interactionSource = playInteraction, indication = null, onClick = onTogglePlay)
                        .testTag("mini_player_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(46.dp)) {
                        val t = clock.value
                        val miniRingDeg = clockAngleDeg(t, if (playback.isPlaying || playback.isResolvingStream) 3.2f else 6.0f)
                        val miniHaloPulse = clockPulse(t, 0.88f, 1.14f, 2.2f)
                        val r = size.minDimension / 2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    NovaViolet.copy(alpha = 0.38f),
                                    AquaCyan.copy(alpha = 0.24f),
                                    Color.Transparent,
                                ),
                                radius = r * miniHaloPulse,
                            ),
                            radius = r * miniHaloPulse,
                        )
                        drawCircle(color = MidnightLyricsBase, radius = r - 4.dp.toPx())
                        rotate(degrees = miniRingDeg) {
                            drawCircle(
                                brush = Brush.sweepGradient(listOf(NovaVioletSoft, AquaCyan, NovaViolet, NovaVioletSoft)),
                                radius = r - 3.5.dp.toPx(),
                                style = Stroke(width = 2.3.dp.toPx()),
                            )
                        }
                    }
                    when {
                        playback.isResolvingStream -> CircularProgressIndicator(
                            color = AquaCyanSoft,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        else -> AnimatedContent(
                            targetState = playback.isPlaying,
                            transitionSpec = {
                                (scaleIn(spring(dampingRatio = 0.65f)) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(tween(130)) + fadeOut(tween(130)))
                            },
                            label = "mini_play_morph",
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pausar" else "Reproducir",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = AquaCyan,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
            )
        }
    }
}

/**
 * Barra inferior flotante tipo cápsula de vidrio esmerilado con pestañas animadas en español latino.
 */
@Composable
fun FloatingPillNavBar(
    selectedTab: TopTab,
    onSelectTab: (TopTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clock = LocalAmbientClock.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = FrostedGlassPill,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(16.dp, CircleShape, ambientColor = MidnightLyricsBase, spotColor = AquaCyan.copy(alpha = 0.45f))
                .glassMeshFinish(
                    shape = CircleShape,
                    cornerRadiusDp = 32.dp,
                    highlightAlpha = 0.16f,
                    rimAlpha = 0.34f,
                )
                .animatedLiquidGlassBorder(
                    shape = CircleShape,
                    widthDp = 1.35.dp,
                    durationSec = 5.0f,
                    alphaScale = 1.05f,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TopTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) AquaCyan.copy(alpha = 0.18f) else Color.Transparent,
                        animationSpec = tween(260),
                        label = "tab_pill",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) AquaCyanSoft else SteelSilver.copy(alpha = 0.78f),
                        animationSpec = tween(260),
                        label = "tab_tint",
                    )
                    val itemScale by animateFloatAsState(
                        targetValue = when {
                            pressed -> 0.88f
                            selected -> 1.04f
                            else -> 1f
                        },
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = 480f),
                        label = "tab_scale",
                    )

                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.18f else 0.96f,
                        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
                        label = "tab_icon_scale",
                    )
                    val iconOffsetY by animateDpAsState(
                        targetValue = if (selected) (-1).dp else 0.dp,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = 420f),
                        label = "tab_icon_y",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .scale(itemScale)
                            .clip(CircleShape)
                            .background(pillColor)
                            .then(
                                if (selected) Modifier.animatedLiquidGlassBorder(
                                    shape = CircleShape,
                                    widthDp = 1.25.dp,
                                    durationSec = 3.8f,
                                    alphaScale = 1.05f,
                                ) else Modifier
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelectTab(tab) },
                            )
                            .testTag("nav_tab_${tab.route}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(30.dp)) {
                                    val t = clock.value
                                    val r = size.minDimension / 2f
                                    if (selected) {
                                        val p = clockPulse(t, 0.88f, 1.14f, 2.0f)
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    AquaCyan.copy(alpha = 0.36f),
                                                    NovaViolet.copy(alpha = 0.20f),
                                                    Color.Transparent,
                                                ),
                                                radius = r * p,
                                            ),
                                            radius = r * p,
                                        )
                                    }
                                    rotate(degrees = clockAngleDeg(t, if (selected) 3.8f else 7.2f, reverse = tab.ordinal % 2 == 1)) {
                                        drawCircle(
                                            brush = Brush.sweepGradient(
                                                listOf(
                                                    AquaCyan.copy(alpha = if (selected) 0.95f else 0.38f),
                                                    NovaVioletSoft.copy(alpha = if (selected) 0.88f else 0.32f),
                                                    Color.Transparent,
                                                    AquaCyanSoft.copy(alpha = if (selected) 0.88f else 0.32f),
                                                    AquaCyan.copy(alpha = if (selected) 0.95f else 0.38f),
                                                ),
                                            ),
                                            radius = r - 1.5.dp.toPx(),
                                            style = Stroke(width = if (selected) 1.7.dp.toPx() else 1.0.dp.toPx()),
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            val pulse = if (selected) clockPulse(clock.value, 0.96f, 1.08f, 2.2f) else 1f
                                            scaleX = iconScale * pulse
                                            scaleY = iconScale * pulse
                                            translationY = iconOffsetY.toPx()
                                        },
                                )
                            }
                            AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.6f), initialScale = 0.8f),
                                exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.8f),
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
