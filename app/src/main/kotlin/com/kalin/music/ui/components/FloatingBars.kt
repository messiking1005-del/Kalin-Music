package com.kalin.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.theme.RoseLike

enum class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    SEARCH("search", "Search", Icons.Rounded.Search, Icons.Outlined.Search),
    LIBRARY("library", "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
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
    val accent = Color(song.accentHex)
    val progress = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(20.dp, RoundedCornerShape(22.dp), ambientColor = com.kalin.music.ui.theme.ElectricCyan, spotColor = com.kalin.music.ui.theme.ElectricCyan)
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(
                    listOf(com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.72f), com.kalin.music.ui.theme.CobaltNeon.copy(alpha = 0.55f), com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.4f))
                ),
                shape = RoundedCornerShape(22.dp),
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(
                    artworkUri = song.artworkUri,
                    contentDescription = song.title,
                    accentHex = song.accentHex,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .size(46.dp)
                        .border(1.dp, com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    GlowingOutlinedText(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fillColor = com.kalin.music.ui.theme.ChromeSilver,
                        glowColor = com.kalin.music.ui.theme.ElectricCyan,
                        strokeWidthDp = 1.1.dp,
                        glowRadius = 9f,
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        contentDescription = if (song.liked) "Unlike song" else "Like song",
                        tint = if (song.liked) RoseLike else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .shadow(10.dp, CircleShape, spotColor = com.kalin.music.ui.theme.NeonAqua)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(com.kalin.music.ui.theme.NeonAqua, com.kalin.music.ui.theme.CobaltNeon)
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = com.kalin.music.ui.theme.NeonAqua,
                trackColor = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
            )
        }
    }
}

/**
 * Floating 64dp stadium pill navigation bar inspired by Mochy Music's AppNavigation.kt,
 * with explicit WindowInsets.navigationBars handling for edge-to-edge safety.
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
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(20.dp, CircleShape, ambientColor = com.kalin.music.ui.theme.CobaltNeon, spotColor = com.kalin.music.ui.theme.ElectricCyan)
                .border(
                    1.2.dp,
                    Brush.horizontalGradient(
                        listOf(
                            com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.65f),
                            com.kalin.music.ui.theme.CobaltNeon.copy(alpha = 0.45f),
                            com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.65f),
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
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            com.kalin.music.ui.theme.ElectricCyan.copy(alpha = 0.24f)
                        } else Color.Transparent,
                        animationSpec = spring(),
                        label = "tab_pill",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) {
                            com.kalin.music.ui.theme.NeonAqua
                        } else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "tab_tint",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .clip(CircleShape)
                            .background(pillColor)
                            .then(
                                if (selected) Modifier.border(
                                    1.dp,
                                    com.kalin.music.ui.theme.NeonAqua.copy(alpha = 0.45f),
                                    CircleShape,
                                ) else Modifier
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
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
                                modifier = Modifier.size(22.dp),
                            )
                            if (selected) {
                                GlowingOutlinedText(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fillColor = com.kalin.music.ui.theme.ChromeSilver,
                                    glowColor = com.kalin.music.ui.theme.ElectricCyan,
                                    strokeWidthDp = 0.9.dp,
                                    glowRadius = 7f,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
