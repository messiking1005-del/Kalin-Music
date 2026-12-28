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
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlassPill
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple
import com.kalin.music.ui.theme.NeonPurpleGlow
import com.kalin.music.ui.theme.PlayerCoreNavy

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

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0x52053D4A),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(18.dp, RoundedCornerShape(24.dp), ambientColor = Color(0xFF03232A), spotColor = ElectricCyan)
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        FrostedBorder.copy(alpha = 0.8f),
                        Color.White.copy(alpha = 0.35f),
                        FrostedBorder.copy(alpha = 0.8f),
                    )
                ),
                shape = RoundedCornerShape(24.dp),
            )
            .clip(RoundedCornerShape(24.dp))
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
                        .border(1.dp, FrostedBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    GlowingOutlinedText(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fillColor = Color.White,
                        glowColor = ElectricCyan,
                        strokeWidthDp = 1.2.dp,
                        glowRadius = 8f,
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9F7FA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("mini_player_like"),
                ) {
                    Icon(
                        imageVector = if (song.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (song.liked) "Quitar de favoritos" else "Agregar a favoritos",
                        tint = if (song.liked) Color.White else Color(0xFFD5F3F7),
                        modifier = Modifier.size(22.dp).scale(heartScale),
                    )
                }
                val ringAnim = rememberInfiniteTransition(label = "mini_ring")
                val miniRingDeg by ringAnim.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(if (playback.isPlaying || playback.isResolvingStream) 2800 else 7500, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "mini_ring_deg",
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .scale(playScale)
                        .clickable(interactionSource = playInteraction, indication = null, onClick = onTogglePlay)
                        .testTag("mini_player_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(42.dp)) {
                        drawCircle(color = PlayerCoreNavy, radius = size.minDimension / 2f - 2.dp.toPx())
                        rotate(degrees = miniRingDeg) {
                            drawCircle(
                                brush = Brush.sweepGradient(listOf(NeonPurpleGlow, NeonAqua, NeonPurple, NeonPurpleGlow)),
                                radius = size.minDimension / 2f - 1.5.dp.toPx(),
                                style = Stroke(width = 2.4.dp.toPx()),
                            )
                        }
                    }
                    when {
                        playback.isResolvingStream -> CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        else -> AnimatedContent(
                            targetState = playback.isPlaying,
                            transitionSpec = {
                                (scaleIn(spring(dampingRatio = 0.45f)) + fadeIn(tween(140))) togetherWith
                                    (scaleOut(tween(110)) + fadeOut(tween(110)))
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
                color = NeonAqua,
                trackColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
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
                .shadow(18.dp, CircleShape, ambientColor = Color(0xFF032128), spotColor = ElectricCyan)
                .border(
                    1.2.dp,
                    Brush.horizontalGradient(
                        listOf(
                            FrostedBorder.copy(alpha = 0.72f),
                            Color.White.copy(alpha = 0.35f),
                            FrostedBorder.copy(alpha = 0.72f),
                        )
                    ),
                    CircleShape,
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
                        targetValue = if (selected) Color(0x42FFFFFF) else Color.Transparent,
                        animationSpec = spring(),
                        label = "tab_pill",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) Color.White else Color(0xCCD5F3F7),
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
                                if (selected) Modifier.border(
                                    1.dp,
                                    FrostedBorder.copy(alpha = 0.78f),
                                    CircleShape,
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
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        translationY = iconOffsetY.toPx()
                                    },
                            )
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
