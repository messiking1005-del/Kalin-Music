package com.kalin.music.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.RepeatModeState
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.lyrics.LrclibClient
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.AudioFormatBadge
import com.kalin.music.ui.components.formatDuration
import com.kalin.music.ui.theme.RoseLike
import java.util.Locale

private enum class PlayerPanelMode { ARTWORK, LYRICS, QUEUE }

@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    lyrics: LyricsEntity?,
    lyricsFontSizeSp: Float,
    isFetchingLyrics: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onFetchLyrics: (SongEntity) -> Unit,
    onAdjustLyricsOffset: (SongEntity, Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onPlayQueueItem: (SongEntity) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
) {
    val song = playback.currentSong ?: return
    var panelMode by remember { mutableStateOf(PlayerPanelMode.ARTWORK) }
    var vinylMode by remember { mutableStateOf(false) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragPos by remember { mutableFloatStateOf(0f) }

    val accent = Color(song.accentHex)
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            accent.copy(alpha = 0.50f),
            Color(0xFF061538),
            Color(0xFF030615),
        )
    )

    val spinTransition = rememberInfiniteTransition(label = "vinyl")
    val spinDeg by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("player_dismiss_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Text(
                        text = song.album,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onOpenSleepTimer,
                    modifier = Modifier.testTag("player_sleep_timer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep timer",
                        tint = if (playback.sleepTimerMinutesRemaining > 0) accent else Color.White,
                    )
                }
            }

            // Center Panel: Artwork / Synced Lyrics / Queue
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(targetState = panelMode, label = "player_panel") { mode ->
                    when (mode) {
                        PlayerPanelMode.ARTWORK -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .aspectRatio(1f)
                                        .clip(if (vinylMode) CircleShape else RoundedCornerShape(28.dp))
                                        .border(
                                            width = if (vinylMode) 6.dp else 1.dp,
                                            color = if (vinylMode) Color.Black.copy(alpha = 0.75f)
                                            else Color.White.copy(alpha = 0.16f),
                                            shape = if (vinylMode) CircleShape else RoundedCornerShape(28.dp),
                                        )
                                        .clickable { vinylMode = !vinylMode },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ArtworkImage(
                                        artworkUri = song.artworkUri,
                                        contentDescription = song.title,
                                        accentHex = song.accentHex,
                                        cornerRadius = if (vinylMode) 200.dp else 28.dp,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .rotate(if (vinylMode && playback.isPlaying) spinDeg else 0f),
                                    )
                                    if (vinylMode) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF0A0912))
                                                .border(2.dp, accent, CircleShape),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AudioFormatBadge(label = song.formatLabel, accentColor = accent)
                                    AudioFormatBadge(
                                        label = "${song.sampleRateHz / 1000} kHz • ${song.bitrateKbps} kbps",
                                        accentColor = accent,
                                    )
                                    if (playback.sleepTimerMinutesRemaining > 0) {
                                        AudioFormatBadge(
                                            label = "${playback.sleepTimerMinutesRemaining}m sleep",
                                            accentColor = Color(0xFFF59E0B),
                                        )
                                    }
                                }
                            }
                        }

                        PlayerPanelMode.LYRICS -> {
                            LyricsPanel(
                                song = song,
                                lyrics = lyrics,
                                positionMs = playback.positionMs + song.lyricsOffsetMs,
                                fontSizeSp = lyricsFontSizeSp,
                                isFetching = isFetchingLyrics,
                                accent = accent,
                                onSeek = { targetMs -> onSeek((targetMs - song.lyricsOffsetMs).coerceAtLeast(0L)) },
                                onFetchOnline = { onFetchLyrics(song) },
                                onAdjustOffset = { delta -> onAdjustLyricsOffset(song, delta) },
                            )
                        }

                        PlayerPanelMode.QUEUE -> {
                            QueuePanel(
                                queue = playback.queue,
                                currentIndex = playback.currentIndex,
                                isPlaying = playback.isPlaying,
                                onPlay = onPlayQueueItem,
                                onMove = onMoveQueueItem,
                                onRemove = onRemoveQueueItem,
                            )
                        }
                    }
                }
            }

            // Song Title / Artist / Like / Add
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    com.kalin.music.ui.components.GlowingOutlinedText(
                        text = song.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fillColor = Color.White,
                        glowColor = accent,
                        strokeWidthDp = 1.6.dp,
                        glowRadius = 16f,
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { onAddToPlaylist(song) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = Color.White,
                    )
                }
                IconButton(
                    onClick = { onToggleLike(song) },
                    modifier = Modifier.testTag("player_like_button"),
                ) {
                    Icon(
                        imageVector = if (song.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (song.liked) "Unlike song" else "Like song",
                        tint = if (song.liked) RoseLike else Color.White,
                    )
                }
            }

            // Seekbar
            val durationF = playback.durationMs.coerceAtLeast(1L).toFloat()
            val shownPos = if (isDraggingSlider) sliderDragPos else playback.positionMs.toFloat()
            Slider(
                value = shownPos.coerceIn(0f, durationF),
                onValueChange = {
                    isDraggingSlider = true
                    sliderDragPos = it
                },
                onValueChangeFinished = {
                    onSeek(sliderDragPos.toLong())
                    isDraggingSlider = false
                },
                valueRange = 0f..durationF,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_seek_slider"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(shownPos.toLong()),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Text(
                    text = formatDuration(playback.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }

            Spacer(Modifier.height(10.dp))

            // Primary transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Toggle shuffle",
                        tint = if (playback.shuffleEnabled) accent else Color.White.copy(alpha = 0.65f),
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable(onClick = onTogglePlay)
                        .testTag("player_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp),
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (playback.repeatMode == RepeatModeState.ONE) {
                            Icons.Rounded.RepeatOne
                        } else Icons.Rounded.Repeat,
                        contentDescription = "Cycle repeat mode",
                        tint = if (playback.repeatMode != RepeatModeState.OFF) accent else Color.White.copy(alpha = 0.65f),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Secondary tool strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        panelMode = if (panelMode == PlayerPanelMode.LYRICS) PlayerPanelMode.ARTWORK
                        else PlayerPanelMode.LYRICS
                    },
                    modifier = Modifier.testTag("player_lyrics_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Lyrics",
                        tint = if (panelMode == PlayerPanelMode.LYRICS) accent else Color.White.copy(alpha = 0.75f),
                    )
                }

                IconButton(
                    onClick = {
                        val nextSpeed = when {
                            playback.speed < 1.0f -> 1.0f
                            playback.speed < 1.25f -> 1.25f
                            playback.speed < 1.5f -> 1.5f
                            playback.speed < 2.0f -> 2.0f
                            else -> 0.75f
                        }
                        onSetSpeed(nextSpeed)
                    },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "Playback speed",
                            tint = if (playback.speed != 1f) accent else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.2gx", playback.speed),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }

                IconButton(
                    onClick = { vinylMode = !vinylMode; panelMode = PlayerPanelMode.ARTWORK },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = "Toggle vinyl disc view",
                        tint = if (vinylMode && panelMode == PlayerPanelMode.ARTWORK) accent else Color.White.copy(alpha = 0.75f),
                    )
                }

                IconButton(
                    onClick = onOpenEqualizer,
                    modifier = Modifier.testTag("player_eq_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = "Equalizer and Audio FX",
                        tint = Color.White.copy(alpha = 0.75f),
                    )
                }

                IconButton(
                    onClick = {
                        panelMode = if (panelMode == PlayerPanelMode.QUEUE) PlayerPanelMode.ARTWORK
                        else PlayerPanelMode.QUEUE
                    },
                    modifier = Modifier.testTag("player_queue_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Playback queue",
                        tint = if (panelMode == PlayerPanelMode.QUEUE) accent else Color.White.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsPanel(
    song: SongEntity,
    lyrics: LyricsEntity?,
    positionMs: Long,
    fontSizeSp: Float,
    isFetching: Boolean,
    accent: Color,
    onSeek: (Long) -> Unit,
    onFetchOnline: () -> Unit,
    onAdjustOffset: (Int) -> Unit,
) {
    val lines = remember(lyrics?.syncedLrc) { LrclibClient.parseLrc(lyrics?.syncedLrc.orEmpty()) }
    val activeIdx = remember(lines, positionMs) {
        lines.indexOfLast { it.timestampMs <= positionMs }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        if (lines.isNotEmpty() && activeIdx in lines.indices) {
            runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = lyrics?.source ?: "No lyrics yet",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.7f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = false,
                    onClick = { onAdjustOffset(-250) },
                    label = { Text("-0.25s", style = MaterialTheme.typography.labelSmall) },
                )
                Text(
                    text = String.format(Locale.US, "%+.2fs", song.lyricsOffsetMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
                FilterChip(
                    selected = false,
                    onClick = { onAdjustOffset(250) },
                    label = { Text("+0.25s", style = MaterialTheme.typography.labelSmall) },
                )
                IconButton(onClick = onFetchOnline, enabled = !isFetching) {
                    if (isFetching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Fetch lyrics from LRCLib", tint = Color.White)
                    }
                }
            }
        }

        if (lines.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No synced lyrics saved for this track.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onFetchOnline) {
                        Text("Search LRCLib", color = accent)
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(lines) { idx, line ->
                    val isActive = idx == activeIdx
                    if (isActive) {
                        com.kalin.music.ui.components.GlowingOutlinedText(
                            text = line.text,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp + 8f).sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            fillColor = Color.White,
                            glowColor = accent,
                            strokeWidthDp = 1.4.dp,
                            glowRadius = 14f,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSeek(line.timestampMs) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                        )
                    } else {
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp + 8f).sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color.White.copy(alpha = 0.36f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSeek(line.timestampMs) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePanel(
    queue: List<SongEntity>,
    currentIndex: Int,
    isPlaying: Boolean,
    onPlay: (SongEntity) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Black.copy(alpha = 0.34f),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Up Next (${queue.size})",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(queue, key = { idx, item -> "${idx}_${item.id}" }) { idx, item ->
                    val isCurrent = idx == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                            .clickable { onPlay(item) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkImage(
                            artworkUri = item.artworkUri,
                            contentDescription = item.title,
                            accentHex = item.accentHex,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                            )
                        }
                        if (idx > 0) {
                            IconButton(onClick = { onMove(idx, idx - 1) }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < queue.lastIndex) {
                            IconButton(onClick = { onMove(idx, idx + 1) }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                            }
                        }
                        if (queue.size > 1) {
                            IconButton(onClick = { onRemove(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
