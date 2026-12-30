package com.kalin.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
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
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.RepeatModeState
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.data.online.YouTubeMusicClient
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.AnimatedGlassCircleButton
import com.kalin.music.ui.components.AnimatedGlowIconButton
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.GlowingOutlinedText
import com.kalin.music.ui.components.LiquidGlassBackground
import com.kalin.music.ui.components.LiquidGlassMode
import com.kalin.music.ui.components.LocalAmbientClock
import com.kalin.music.ui.components.LyricFlowCinematicPanel
import com.kalin.music.ui.components.LyricsOffsetDialog
import com.kalin.music.data.prefs.SongBookmark
import com.kalin.music.ui.components.SongActionsMenuDialog
import com.kalin.music.ui.components.SongBookmarksDialog
import com.kalin.music.ui.components.SongInfoDialog
import com.kalin.music.ui.components.animatedLiquidGlassBorder
import com.kalin.music.ui.components.clockAngleDeg
import com.kalin.music.ui.components.clockPulse
import com.kalin.music.ui.components.formatDuration
import com.kalin.music.ui.components.shareLyricCard
import com.kalin.music.ui.theme.LocalArtworkPalette
import com.kalin.music.ui.theme.AquaCyan
import com.kalin.music.ui.theme.AquaCyanSoft
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlassPill
import com.kalin.music.ui.theme.MidnightBlue
import com.kalin.music.ui.theme.MidnightLyricsBase
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple
import com.kalin.music.ui.theme.NeonPurpleGlow
import com.kalin.music.ui.theme.NeonRingCyan
import com.kalin.music.ui.theme.NovaViolet
import com.kalin.music.ui.theme.NovaVioletSoft
import com.kalin.music.ui.theme.PlayerCoreNavy
import com.kalin.music.ui.theme.SteelSilver
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

private enum class PlayerPanelMode { ARTWORK, LYRICS, QUEUE }

@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    themeMode: ThemeMode,
    lyrics: LyricsEntity?,
    lyricsFontSizeSp: Float,
    vinylModeDefault: Boolean,
    isFetchingLyrics: Boolean,
    isVideoMode: Boolean,
    isSearchingVideo: Boolean,
    isDownloaded: Boolean,
    isDisliked: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (SongEntity) -> Unit,
    onDislikeSong: (SongEntity) -> Unit,
    onShareSong: (SongEntity) -> Unit,
    onRevertToOriginal: (SongEntity) -> Unit,
    onToggleVideoMode: (SongEntity) -> Unit,
    onSetVideoMode: (SongEntity, Boolean) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onStartRadio: (SongEntity) -> Unit,
    onPlayNext: (SongEntity) -> Unit,
    onAddToQueue: (SongEntity) -> Unit,
    onDownloadSong: (SongEntity) -> Unit,
    onRemoveFromCache: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onFetchLyrics: (SongEntity) -> Unit,
    onAdjustLyricsOffset: (SongEntity, Int) -> Unit,
    onSetLyricsOffsetExact: (SongEntity, Int) -> Unit,
    onCopyLog: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onPlayQueueItem: (SongEntity) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onVideoSlotBoundsChanged: (Rect?) -> Unit,
    bookmarks: List<SongBookmark> = emptyList(),
    onAddBookmark: (SongEntity, Long, String) -> Unit = { _, _, _ -> },
    onRemoveBookmark: (String) -> Unit = {},
    onFilterRemixes: () -> Unit = {},
    onFilterArtist: () -> Unit = {},
) {
    val song = playback.currentSong ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val artworkPalette = LocalArtworkPalette.current
    var panelMode by remember { mutableStateOf(PlayerPanelMode.ARTWORK) }
    var vinylMode by remember(vinylModeDefault) { mutableStateOf(vinylModeDefault) }
    var isDraggingWave by remember { mutableStateOf(false) }
    var waveDragFraction by remember { mutableFloatStateOf(0f) }
    var showActionsMenu by remember { mutableStateOf(false) }
    var showSongInfo by remember { mutableStateOf(false) }
    var showLyricsOffsetDialog by remember { mutableStateOf(false) }
    var showDriveMode by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    val songBookmarks = remember(bookmarks, song.id) { bookmarks.filter { it.songId == song.id } }

    val currentIsYt = remember(song.uri) { YouTubeMusicClient.extractVideoId(song.uri) != null }
    val showVideoFrame = isVideoMode && currentIsYt

    // Si se activa el modo video, aseguramos que el panel esté mostrando el contenedor de portada/video
    LaunchedEffect(showVideoFrame) {
        if (showVideoFrame) panelMode = PlayerPanelMode.ARTWORK
    }
    DisposableEffect(showVideoFrame, panelMode) {
        if (!showVideoFrame || panelMode != PlayerPanelMode.ARTWORK) {
            onVideoSlotBoundsChanged(null)
        }
        onDispose { onVideoSlotBoundsChanged(null) }
    }

    val clock = LocalAmbientClock.current
    var lyricsDarkAlpha by remember { mutableFloatStateOf(if (panelMode == PlayerPanelMode.LYRICS) 1f else 0f) }
    LaunchedEffect(panelMode) {
        val target = if (panelMode == PlayerPanelMode.LYRICS) 1f else 0f
        val start = lyricsDarkAlpha
        if (abs(target - start) < 0.005f) {
            lyricsDarkAlpha = target
            return@LaunchedEffect
        }
        val durationNs = 420_000_000L
        var startNanos = -1L
        while (true) {
            val done = withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                val raw = ((frameNanos - startNanos).toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - raw) * (1f - raw) * (1f - raw)
                lyricsDarkAlpha = start + (target - start) * eased
                raw >= 1f
            }
            if (done) break
        }
    }

    val durationMs = playback.durationMs.coerceAtLeast(1L)
    val activeFraction = if (isDraggingWave) waveDragFraction
    else (playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val shownPosMs = (activeFraction * durationMs).toLong()

    val sampleRateLabel = if (song.sampleRateHz >= 44000) "44.1 kHz" else "${song.sampleRateHz / 1000} kHz"
    val qualityPillText = if (song.formatLabel == "YT" || song.bitrateKbps <= 0) {
        "YouTube • Oficial"
    } else {
        "$sampleRateLabel • ${song.bitrateKbps} kbps • ${song.formatLabel}"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Fondo Liquid Glass AQUA NOVA – MIDNIGHT con transición fluida hacia Modo Midnight en Letras
        LiquidGlassBackground(
            themeMode = themeMode,
            mode = LiquidGlassMode.AMBIENT,
        )
        if (lyricsDarkAlpha > 0.01f) {
            LiquidGlassBackground(
                themeMode = themeMode,
                mode = LiquidGlassMode.MIDNIGHT_LYRICS,
                modifier = Modifier.alpha(lyricsDarkAlpha),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(6.dp))

            // Barra superior: botón circular < a la izquierda + acciones discretas a la derecha
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedGlassCircleButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = "Volver",
                    onClick = onDismiss,
                    sizeDp = 46.dp,
                    iconSizeDp = 28.dp,
                    modifier = Modifier.testTag("player_dismiss_button"),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.Speed,
                        contentDescription = "Velocidad de reproducción",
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
                        sizeDp = 40.dp,
                        iconSizeDp = 19.dp,
                        active = playback.speed != 1f,
                        tint = if (playback.speed != 1f) NeonAqua else Color.White,
                    )
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.DirectionsCar,
                        contentDescription = "Modo conducción",
                        onClick = { showDriveMode = true },
                        sizeDp = 40.dp,
                        iconSizeDp = 19.dp,
                        modifier = Modifier.testTag("player_drive_mode_button"),
                    )
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.Equalizer,
                        contentDescription = "Ecualizador y efectos",
                        onClick = onOpenEqualizer,
                        sizeDp = 40.dp,
                        iconSizeDp = 20.dp,
                        modifier = Modifier.testTag("player_eq_button"),
                    )
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.Bedtime,
                        contentDescription = "Temporizador",
                        onClick = onOpenSleepTimer,
                        sizeDp = 40.dp,
                        iconSizeDp = 19.dp,
                        active = playback.sleepTimerMinutesRemaining > 0,
                        tint = if (playback.sleepTimerMinutesRemaining > 0) NeonAqua else Color.White,
                        modifier = Modifier.testTag("player_sleep_timer_button"),
                    )
                    AnimatedGlassCircleButton(
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Agregar a playlist",
                        onClick = { onAddToPlaylist(song) },
                        sizeDp = 40.dp,
                        iconSizeDp = 20.dp,
                    )
                    AnimatedGlassCircleButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Más opciones de la canción",
                        onClick = { showActionsMenu = true },
                        sizeDp = 40.dp,
                        iconSizeDp = 21.dp,
                        modifier = Modifier.testTag("player_more_options_button"),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Selector visible Solo audio / Video sin interrumpir la reproducción
            AudioVideoModeToggle(
                isVideoActive = showVideoFrame,
                isSearchingVideo = isSearchingVideo,
                onSelectAudio = { onSetVideoMode(song, false) },
                onSelectVideo = { onSetVideoMode(song, true) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            // Panel central: Portada con halo turquesa / Letras sincronizadas / Cola
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(targetState = panelMode, label = "player_panel") { mode ->
                    when (mode) {
                        PlayerPanelMode.ARTWORK -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                val effectiveVinyl = vinylMode && !showVideoFrame
                                val shape = if (effectiveVinyl) CircleShape else RoundedCornerShape(24.dp)
                                // Halo ambiental sutil AQUA NOVA detrás de la portada
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .aspectRatio(1f)
                                        .graphicsLayer {
                                            val t = clock.value
                                            val s = if (playback.isPlaying) {
                                                clockPulse(t, 0.92f, 1.08f, 2.8f)
                                            } else {
                                                clockPulse(t, 0.94f, 1.03f, 4.4f)
                                            }
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .clip(shape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    AquaCyan.copy(alpha = 0.24f),
                                                    NovaViolet.copy(alpha = 0.14f),
                                                    Color.Transparent,
                                                )
                                            )
                                        ),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (showVideoFrame) 0.98f else 0.89f)
                                        .aspectRatio(if (showVideoFrame) 16f / 9f else 1f)
                                        .onGloballyPositioned { coords ->
                                            if (showVideoFrame && panelMode == PlayerPanelMode.ARTWORK) {
                                                onVideoSlotBoundsChanged(coords.boundsInRoot())
                                            }
                                        }
                                        .shadow(
                                            elevation = 24.dp,
                                            shape = shape,
                                            ambientColor = MidnightLyricsBase,
                                            spotColor = AquaCyan.copy(alpha = 0.45f),
                                        )
                                        .clip(shape)
                                        .border(
                                            width = if (effectiveVinyl) 5.dp else 1.0.dp,
                                            color = if (showVideoFrame) AquaCyan.copy(alpha = 0.78f)
                                            else if (effectiveVinyl) MidnightLyricsBase.copy(alpha = 0.85f)
                                            else FrostedBorder.copy(alpha = 0.48f),
                                            shape = shape,
                                        )
                                        .background(if (showVideoFrame) Color(0xFF000519) else Color.Transparent)
                                        .clickable { if (!showVideoFrame) vinylMode = !vinylMode },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ArtworkImage(
                                        artworkUri = song.artworkUri,
                                        contentDescription = song.title,
                                        accentHex = song.accentHex,
                                        cornerRadius = if (effectiveVinyl) 220.dp else 24.dp,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                rotationZ = if (effectiveVinyl && playback.isPlaying) {
                                                    clockAngleDeg(clock.value, 12f)
                                                } else 0f
                                            },
                                    )
                                    if (effectiveVinyl) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(PlayerCoreNavy)
                                                .border(2.5.dp, NeonAqua, CircleShape),
                                        )
                                    }
                                    if (showVideoFrame && playback.errorMessage != null) {
                                        val ctx = LocalContext.current
                                        val ytId = YouTubeMusicClient.extractVideoId(song.uri)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color(0xE0000519))
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Text(
                                                    text = playback.errorMessage,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.White,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color(0x5500C9C9),
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .clickable(onClick = onTogglePlay)
                                                            .testTag("video_retry_button"),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Refresh,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                            Text("Reintentar", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                                        }
                                                    }
                                                    if (ytId != null) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = Color(0x33FFFFFF),
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .clickable {
                                                                    runCatching {
                                                                        ctx.startActivity(
                                                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$ytId"))
                                                                        )
                                                                    }
                                                                }
                                                                .testTag("video_open_youtube_button"),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(16.dp),
                                                                )
                                                                Text("YouTube", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PlayerPanelMode.LYRICS -> {
                            LyricFlowCinematicPanel(
                                song = song,
                                lyrics = lyrics,
                                positionMs = playback.positionMs + song.lyricsOffsetMs,
                                isPlaying = playback.isPlaying,
                                fontSizeSp = lyricsFontSizeSp,
                                isFetching = isFetchingLyrics,
                                onSeek = { targetMs -> onSeek((targetMs - song.lyricsOffsetMs).coerceAtLeast(0L)) },
                                onFetchOnline = { onFetchLyrics(song) },
                                onAdjustOffset = { delta -> onAdjustLyricsOffset(song, delta) },
                                onShareLyrics = { selected ->
                                    scope.launch {
                                        shareLyricCard(context, song, selected, artworkPalette)
                                            .onFailure { err ->
                                                android.widget.Toast.makeText(
                                                    context,
                                                    err.message ?: "No se pudo crear la tarjeta",
                                                    android.widget.Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                    }
                                },
                            )
                        }

                        PlayerPanelMode.QUEUE -> {
                            QueuePanel(
                                queue = playback.queue,
                                currentIndex = playback.currentIndex,
                                onPlay = onPlayQueueItem,
                                onMove = onMoveQueueItem,
                                onRemove = onRemoveQueueItem,
                                onFilterRemixes = onFilterRemixes,
                                onFilterArtist = onFilterArtist,
                                onOnlySimilar = { onStartRadio(song) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Fila de Título + Artista + Botón circular de letras (idéntica a la imagen)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    GlowingOutlinedText(
                        text = song.title.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 24.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        fillColor = Color.White,
                        glowColor = ElectricCyan,
                        strokeWidthDp = 2.4.dp,
                        glowRadius = 9f,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    GlowingOutlinedText(
                        text = song.artist,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        fillColor = Color.White,
                        glowColor = MidnightLyricsBase,
                        strokeWidthDp = 1.4.dp,
                        glowRadius = 5f,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${song.album} • ${song.genre}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = SteelSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                LyricsBubbleGlassButton(
                    active = panelMode == PlayerPanelMode.LYRICS,
                    onClick = {
                        panelMode = if (panelMode == PlayerPanelMode.LYRICS) PlayerPanelMode.ARTWORK
                        else PlayerPanelMode.LYRICS
                    },
                    modifier = Modifier.testTag("player_lyrics_circle_button"),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Barra de onda de audio animada e interactiva (idéntica a la imagen)
            AnimatedWaveformSeekBar(
                seedKey = song.id,
                progress = activeFraction,
                isPlaying = playback.isPlaying,
                clock = clock,
                onSeekFraction = { frac ->
                    isDraggingWave = true
                    waveDragFraction = frac
                },
                onSeekFinished = { frac ->
                    onSeek((frac * durationMs).toLong())
                    isDraggingWave = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("player_seek_slider"),
            )

            // Tiempos MM:SS y cápsula central de calidad de audio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration(shownPosMs),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x66000A30),
                        modifier = Modifier.animatedLiquidGlassBorder(
                            shape = CircleShape,
                            widthDp = 1.0.dp,
                            durationSec = 5.0f,
                            alphaScale = 0.95f,
                        ),
                    ) {
                        Text(
                            text = if (playback.sleepTimerMinutesRemaining > 0) {
                                "$qualityPillText • ${playback.sleepTimerMinutesRemaining}m"
                            } else qualityPillText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFFEAFDFF),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (songBookmarks.isNotEmpty()) AquaCyan.copy(alpha = 0.35f) else Color(0x66000A30),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showBookmarksDialog = true }
                            .animatedLiquidGlassBorder(
                                shape = CircleShape,
                                widthDp = 1.0.dp,
                                durationSec = 5.2f,
                                alphaScale = 0.95f,
                            )
                            .testTag("player_bookmarks_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Bookmark,
                                contentDescription = "Marcadores",
                                tint = AquaCyanSoft,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (songBookmarks.isNotEmpty()) "${songBookmarks.size}" else "Marca",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                            )
                        }
                    }
                }
                Text(
                    text = formatDuration(playback.durationMs),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Controles principales: |< neón cian • Botón central anillos púrpura/cian || • >| neón cian
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlowingOutlineSkipButton(
                    isNext = false,
                    contentDescription = "Pista anterior",
                    clock = clock,
                    onClick = onPrevious,
                    modifier = Modifier.testTag("player_prev_button"),
                )

                NeonRingPlayPauseButton(
                    isPlaying = playback.isPlaying,
                    isLoading = playback.isResolvingStream,
                    clock = clock,
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("player_play_pause_button"),
                )

                GlowingOutlineSkipButton(
                    isNext = true,
                    contentDescription = "Siguiente pista",
                    clock = clock,
                    onClick = onNext,
                    modifier = Modifier.testTag("player_next_button"),
                )
            }

            Spacer(Modifier.height(20.dp))

            // Barra inferior cápsula de vidrio esmerilado con borde fluido animado
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = FrostedGlassPill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(32.dp),
                        ambientColor = MidnightLyricsBase,
                        spotColor = AquaCyan.copy(alpha = 0.4f),
                    )
                    .animatedLiquidGlassBorder(
                        shape = RoundedCornerShape(32.dp),
                        widthDp = 1.25.dp,
                        durationSec = 4.8f,
                        alphaScale = 1.08f,
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedPillIconButton(
                        active = playback.shuffleEnabled,
                        contentDescription = "Modo aleatorio",
                        onClick = onToggleShuffle,
                    ) { tint ->
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    AnimatedPillIconButton(
                        active = panelMode == PlayerPanelMode.LYRICS,
                        contentDescription = "Mostrar letras",
                        onClick = {
                            panelMode = if (panelMode == PlayerPanelMode.LYRICS) PlayerPanelMode.ARTWORK
                            else PlayerPanelMode.LYRICS
                        },
                        modifier = Modifier.testTag("player_lyrics_toggle"),
                    ) { tint ->
                        LyricsNoteGlyph(color = tint, modifier = Modifier.size(23.dp))
                    }

                    AnimatedPillIconButton(
                        active = song.liked,
                        contentDescription = if (song.liked) "Quitar de favoritos" else "Agregar a favoritos",
                        onClick = { onToggleLike(song) },
                        modifier = Modifier.testTag("player_like_button"),
                    ) { tint ->
                        Icon(
                            imageVector = if (song.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (song.liked) Color.White else tint,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    AnimatedPillIconButton(
                        active = playback.repeatMode != RepeatModeState.OFF,
                        contentDescription = "Repetir",
                        onClick = onCycleRepeat,
                    ) { tint ->
                        Icon(
                            imageVector = if (playback.repeatMode == RepeatModeState.ONE) {
                                Icons.Rounded.RepeatOne
                            } else Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    AnimatedPillIconButton(
                        active = panelMode == PlayerPanelMode.QUEUE,
                        contentDescription = "Cola de reproducción",
                        onClick = {
                            panelMode = if (panelMode == PlayerPanelMode.QUEUE) PlayerPanelMode.ARTWORK
                            else PlayerPanelMode.QUEUE
                        },
                        modifier = Modifier.testTag("player_queue_toggle"),
                    ) { tint ->
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }

        if (showActionsMenu) {
            SongActionsMenuDialog(
                song = song,
                isVideoMode = showVideoFrame,
                isDownloaded = isDownloaded,
                isDisliked = isDisliked,
                onDismiss = { showActionsMenu = false },
                onToggleLike = { onToggleLike(song) },
                onDislike = { onDislikeSong(song) },
                onShare = { onShareSong(song) },
                onRevertToOriginal = { onRevertToOriginal(song) },
                onToggleVideoMode = { onToggleVideoMode(song) },
                onAddToPlaylist = { onAddToPlaylist(song) },
                onStartRadio = { onStartRadio(song) },
                onPlayNext = { onPlayNext(song) },
                onAddToQueue = { onAddToQueue(song) },
                onDownload = { onDownloadSong(song) },
                onRemoveFromCache = { onRemoveFromCache(song) },
                onOpenAlbum = { onOpenAlbum(song.album) },
                onOpenArtist = { onOpenArtist(song.artist) },
                onShowSongInfo = { showSongInfo = true },
                onOpenSleepTimer = onOpenSleepTimer,
                onOpenLyricsOffset = { showLyricsOffsetDialog = true },
                onCopyLog = onCopyLog,
            )
        }

        if (showSongInfo) {
            SongInfoDialog(
                song = song,
                lyrics = lyrics,
                onDismiss = { showSongInfo = false },
            )
        }

        if (showLyricsOffsetDialog) {
            LyricsOffsetDialog(
                currentOffsetMs = song.lyricsOffsetMs,
                onSetOffsetMs = { ms -> onSetLyricsOffsetExact(song, ms) },
                onDismiss = { showLyricsOffsetDialog = false },
            )
        }

        if (showBookmarksDialog) {
            SongBookmarksDialog(
                song = song,
                currentPositionMs = playback.positionMs,
                bookmarks = songBookmarks,
                onAddBookmark = { pos, label -> onAddBookmark(song, pos, label) },
                onJumpToBookmark = onSeek,
                onRemoveBookmark = onRemoveBookmark,
                onDismiss = { showBookmarksDialog = false },
            )
        }

        if (showDriveMode) {
            DriveModeOverlay(
                playback = playback,
                onDismiss = { showDriveMode = false },
                onTogglePlay = onTogglePlay,
                onPrevious = onPrevious,
                onNext = onNext,
                onToggleLike = onToggleLike,
            )
        }
    }
}

@Composable
private fun AudioVideoModeToggle(
    isVideoActive: Boolean,
    isSearchingVideo: Boolean,
    onSelectAudio: () -> Unit,
    onSelectVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillShape = CircleShape
    Surface(
        shape = pillShape,
        color = Color(0x52000A30),
        modifier = modifier
            .animatedLiquidGlassBorder(
                shape = pillShape,
                widthDp = 1.0.dp,
                durationSec = 5.4f,
                alphaScale = 0.92f,
            ),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val audioSelected = !isVideoActive && !isSearchingVideo
            Surface(
                shape = pillShape,
                color = if (audioSelected) Color(0x5500C9C9) else Color.Transparent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(pillShape)
                    .clickable(onClick = onSelectAudio)
                    .testTag("player_mode_audio"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = if (audioSelected) Color.White else SteelSilver,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Solo audio",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (audioSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (audioSelected) Color.White else SteelSilver,
                    )
                }
            }

            val videoSelected = isVideoActive || isSearchingVideo
            Surface(
                shape = pillShape,
                color = if (videoSelected) Color(0x66B000D8) else Color.Transparent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(pillShape)
                    .clickable(enabled = !isSearchingVideo, onClick = onSelectVideo)
                    .testTag("player_mode_video"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isSearchingVideo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = AquaCyanSoft,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = if (videoSelected) Color.White else SteelSilver,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = if (isSearchingVideo) "Buscando..." else "Video",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (videoSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (videoSelected) Color.White else SteelSilver,
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsBubbleGlassButton(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else if (active) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "lyrics_circle_scale",
    )
    val clock = LocalAmbientClock.current

    Box(
        modifier = modifier
            .size(56.dp)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = clock.value
            val ringDeg = clockAngleDeg(t, if (active) 3.8f else 6.5f)
            val pulse = clockPulse(t, 0.92f, if (active) 1.12f else 1.06f, 2.6f)
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (active) AquaCyan else NovaViolet).copy(alpha = if (active) 0.40f else 0.24f),
                        (if (active) NovaViolet else AquaCyan).copy(alpha = if (active) 0.20f else 0.12f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r * pulse,
                ),
                center = center,
                radius = r * pulse,
            )
            drawCircle(
                color = if (active) Color(0x66001A4A) else Color(0x5A000A30),
                radius = r - 4.dp.toPx(),
                center = center,
            )
            rotate(degrees = ringDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            NovaVioletSoft.copy(alpha = if (active) 1f else 0.65f),
                            AquaCyan.copy(alpha = if (active) 1f else 0.72f),
                            NovaViolet.copy(alpha = if (active) 0.92f else 0.50f),
                            AquaCyanSoft.copy(alpha = if (active) 1f else 0.65f),
                            NovaVioletSoft.copy(alpha = if (active) 1f else 0.65f),
                        ),
                        center = center,
                    ),
                    radius = r - 4.dp.toPx(),
                    center = center,
                    style = Stroke(width = if (active) 2.2.dp.toPx() else 1.4.dp.toPx()),
                )
            }
        }
        LyricsNoteGlyph(color = if (active) AquaCyanSoft else Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun LyricsNoteGlyph(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Burbuja de texto / letras
        val bubble = Path().apply {
            moveTo(w * 0.14f, h * 0.18f)
            lineTo(w * 0.72f, h * 0.18f)
            lineTo(w * 0.72f, h * 0.66f)
            lineTo(w * 0.34f, h * 0.66f)
            lineTo(w * 0.14f, h * 0.82f)
            close()
        }
        drawPath(bubble, color = color, style = stroke)
        // Líneas de letra
        drawLine(color, Offset(w * 0.28f, h * 0.34f), Offset(w * 0.58f, h * 0.34f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.28f, h * 0.49f), Offset(w * 0.49f, h * 0.49f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
        // Nota musical pequeña en la esquina derecha
        drawLine(color, Offset(w * 0.80f, h * 0.40f), Offset(w * 0.80f, h * 0.76f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.80f, h * 0.40f), Offset(w * 0.94f, h * 0.34f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
        drawCircle(color, radius = w * 0.085f, center = Offset(w * 0.73f, h * 0.76f))
    }
}

@Composable
private fun AnimatedWaveformSeekBar(
    seedKey: String,
    progress: Float,
    isPlaying: Boolean,
    clock: State<Float>,
    onSeekFraction: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barCount = 46
    val barHeights = remember(seedKey) {
        val rnd = Random(seedKey.hashCode())
        List(barCount) { idx ->
            val centerEnv = 0.45f + 0.55f * sin(idx.toFloat() / barCount * PI.toFloat())
            val wave = rnd.nextFloat() * 0.75f + 0.25f
            (wave * centerEnv).coerceIn(0.16f, 0.96f)
        }
    }

    Canvas(
        modifier = modifier
            .pointerInput(seedKey) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                    onSeekFinished(frac)
                }
            }
            .pointerInput(seedKey) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onSeekFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    },
                    onDragEnd = { onSeekFinished(progress) },
                )
            },
    ) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val step = w / barCount
        val barWidth = (step * 0.48f).coerceAtLeast(3.dp.toPx())
        val activeIdx = (progress * barCount).toInt().coerceIn(0, barCount - 1)
        val t = clock.value
        val wavePhase = ((t % 2.4f) / 2.4f) * (2f * PI.toFloat())

        for (i in 0 until barCount) {
            val base = barHeights[i]
            val distFromHead = abs(i - activeIdx)
            val animBoost = if (isPlaying) {
                val pulse = 0.78f + 0.24f * sin(wavePhase + i * 0.55f)
                val headBoost = if (distFromHead <= 3) 1.0f + (0.30f * (1f - distFromHead / 4f)) else 1f
                pulse * headBoost
            } else {
                0.90f + 0.10f * sin(wavePhase * 0.65f + i * 0.42f)
            }

            val barH = (h * base * animBoost).coerceIn(5.dp.toPx(), h * 0.96f)
            val x = i * step + (step - barWidth) / 2f
            val isActive = i <= activeIdx

            if (isActive && distFromHead <= 2) {
                // Halo brillante en las barras alrededor del cabezal de reproducción
                drawRoundRect(
                    color = ElectricCyan.copy(alpha = 0.55f),
                    topLeft = Offset(x - 2.dp.toPx(), cy - barH / 2f - 2.dp.toPx()),
                    size = Size(barWidth + 4.dp.toPx(), barH + 4.dp.toPx()),
                    cornerRadius = CornerRadius(barWidth, barWidth),
                )
            }

            drawRoundRect(
                color = if (isActive) {
                    if (distFromHead <= 1) Color.White else Color(0xFFE0FFFF)
                } else {
                    Color(0x78C8F2F7)
                },
                topLeft = Offset(x, cy - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
private fun NeonRingPlayPauseButton(
    isPlaying: Boolean,
    isLoading: Boolean,
    clock: State<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 460f),
        label = "play_ring_scale",
    )

    Box(
        modifier = modifier
            .size(116.dp)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = clock.value
            val ringRotation = if (isPlaying || isLoading) clockAngleDeg(t, 4.2f) else clockAngleDeg(t, 8.0f)
            val loadingRotation = clockAngleDeg(t, 1.1f)
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val haloScale = if (isPlaying) {
                clockPulse(t, 0.89f, 1.11f, 2.4f)
            } else {
                clockPulse(t, 0.92f, 1.04f, 3.6f)
            }

            // Resplandor exterior discreto Nova Violet + Aqua Cyan
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NovaViolet.copy(alpha = 0.40f),
                        AquaCyan.copy(alpha = 0.24f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r * 1.02f * haloScale,
                ),
                center = center,
                radius = r * 1.02f * haloScale,
            )

            // Núcleo circular Midnight oscuro
            drawCircle(
                color = MidnightLyricsBase,
                radius = r * 0.68f,
                center = center,
            )

            // Anillos concéntricos Liquid Glass giratorios continuos
            rotate(degrees = ringRotation, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to NovaVioletSoft,
                            0.28f to NovaViolet,
                            0.52f to AquaCyan,
                            0.76f to AquaCyanSoft,
                            1.0f to NovaVioletSoft,
                        ),
                        center = center,
                    ),
                    radius = r * 0.72f,
                    center = center,
                    style = Stroke(width = 3.6.dp.toPx()),
                )
                drawArc(
                    color = NeonRingCyan.copy(alpha = 0.9f),
                    startAngle = 200f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.61f, center.y - r * 0.61f),
                    size = Size(r * 1.22f, r * 1.22f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = NeonPurpleGlow.copy(alpha = 0.85f),
                    startAngle = 15f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.56f, center.y - r * 0.56f),
                    size = Size(r * 1.12f, r * 1.12f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Icono central neón delineado: cargando, doble barra || (pausa) o triángulo (reproducir)
            if (isLoading) {
                rotate(degrees = loadingRotation, pivot = center) {
                    drawArc(
                        color = Color.White,
                        startAngle = 0f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = Offset(center.x - 14.dp.toPx(), center.y - 14.dp.toPx()),
                        size = Size(28.dp.toPx(), 28.dp.toPx()),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            } else if (isPlaying) {
                val barW = 8.dp.toPx()
                val barH = 26.dp.toPx()
                val gap = 6.dp.toPx()
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(center.x - gap / 2f - barW, center.y - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 2.4.dp.toPx()),
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(center.x + gap / 2f, center.y - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 2.4.dp.toPx()),
                )
            } else {
                val tri = Path().apply {
                    moveTo(center.x - 8.dp.toPx(), center.y - 13.dp.toPx())
                    lineTo(center.x + 13.dp.toPx(), center.y)
                    lineTo(center.x - 8.dp.toPx(), center.y + 13.dp.toPx())
                    close()
                }
                drawPath(
                    path = tri,
                    color = Color.White,
                    style = Stroke(width = 2.8.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
private fun GlowingOutlineSkipButton(
    isNext: Boolean,
    contentDescription: String,
    clock: State<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 500f),
        label = "skip_scale",
    )

    Box(
        modifier = modifier
            .size(66.dp)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = clock.value
            val ringRotation = clockAngleDeg(t, 4.8f, reverse = !isNext)
            val pulse = clockPulse(t, 0.91f, 1.09f, 2.6f, phaseOffsetRad = if (isNext) 1.0f else 0f)
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            // Halo radial coordinado con el botón Play
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AquaCyan.copy(alpha = 0.28f),
                        NovaViolet.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r * pulse,
                ),
                center = center,
                radius = r * pulse,
            )
            // Anillo exterior giratorio continuo Nova Violet ↔ Aqua Cyan
            rotate(degrees = ringRotation, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            AquaCyan.copy(alpha = 0.75f),
                            NovaVioletSoft.copy(alpha = 0.55f),
                            Color.Transparent,
                            AquaCyanSoft.copy(alpha = 0.72f),
                            AquaCyan.copy(alpha = 0.75f),
                        ),
                        center = center,
                    ),
                    radius = r * 0.76f,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Canvas(modifier = Modifier.size(32.dp)) {
            val w = size.width
            val h = size.height
            val glowStroke = Stroke(width = 5.5.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
            val mainStroke = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)

            val tri = Path().apply {
                if (isNext) {
                    moveTo(w * 0.12f, h * 0.18f)
                    lineTo(w * 0.68f, h * 0.5f)
                    lineTo(w * 0.12f, h * 0.82f)
                    close()
                } else {
                    moveTo(w * 0.88f, h * 0.18f)
                    lineTo(w * 0.32f, h * 0.5f)
                    lineTo(w * 0.88f, h * 0.82f)
                    close()
                }
            }
            val barX = if (isNext) w * 0.84f else w * 0.16f

            // Resplandor cian suave
            drawPath(tri, color = ElectricCyan.copy(alpha = 0.55f), style = glowStroke)
            drawLine(ElectricCyan.copy(alpha = 0.55f), Offset(barX, h * 0.18f), Offset(barX, h * 0.82f), strokeWidth = 5.5.dp.toPx(), cap = StrokeCap.Round)
            // Trazo principal luminoso
            drawPath(tri, color = Color(0xFFD8FFFF), style = mainStroke)
            drawLine(Color(0xFFD8FFFF), Offset(barX, h * 0.18f), Offset(barX, h * 0.82f), strokeWidth = 2.3.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun AnimatedPillIconButton(
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.78f
            active -> 1.12f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
        label = "pill_icon_scale",
    )
    val clock = LocalAmbientClock.current

    Box(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(42.dp)) {
            val t = clock.value
            val ringDeg = clockAngleDeg(t, if (active) 3.8f else 6.8f)
            val pulse = clockPulse(t, 0.92f, 1.10f, if (active) 2.1f else 3.6f)
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            if (active) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AquaCyan.copy(alpha = 0.30f),
                            NovaViolet.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = r * pulse,
                    ),
                    center = center,
                    radius = r * pulse,
                )
            }
            rotate(degrees = ringDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            NovaVioletSoft.copy(alpha = if (active) 0.94f else 0.44f),
                            AquaCyan.copy(alpha = if (active) 0.98f else 0.48f),
                            Color.Transparent,
                            AquaCyanSoft.copy(alpha = if (active) 0.88f else 0.38f),
                            NovaVioletSoft.copy(alpha = if (active) 0.94f else 0.44f),
                        ),
                        center = center,
                    ),
                    radius = r - 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = if (active) 1.8.dp.toPx() else 1.1.dp.toPx()),
                )
            }
        }
        content(if (active) NeonAqua else Color.White.copy(alpha = 0.92f))
    }
}


@Composable
private fun QueuePanel(
    queue: List<SongEntity>,
    currentIndex: Int,
    onPlay: (SongEntity) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onFilterRemixes: () -> Unit = {},
    onFilterArtist: () -> Unit = {},
    onOnlySimilar: () -> Unit = {},
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0x78000A30),
        modifier = Modifier
            .fillMaxSize()
            .animatedLiquidGlassBorder(
                shape = RoundedCornerShape(24.dp),
                widthDp = 1.25.dp,
                durationSec = 5.2f,
                alphaScale = 1.05f,
            ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "A continuación (${queue.size})",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = false,
                    onClick = onFilterRemixes,
                    label = { Text("Sin remixes / vivo", color = Color.White, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color(0x4500C9C9)),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true, selected = false,
                        borderColor = AquaCyanSoft.copy(alpha = 0.45f), selectedBorderColor = Color.White,
                    ),
                    modifier = Modifier.testTag("queue_filter_no_remixes"),
                )
                FilterChip(
                    selected = false,
                    onClick = onFilterArtist,
                    label = { Text("No repetir artista", color = Color.White, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color(0x45B000D8)),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true, selected = false,
                        borderColor = NovaVioletSoft.copy(alpha = 0.45f), selectedBorderColor = Color.White,
                    ),
                    modifier = Modifier.testTag("queue_filter_no_repeat_artist"),
                )
                FilterChip(
                    selected = false,
                    onClick = onOnlySimilar,
                    label = { Text("Solo similares", color = Color.White, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color(0x38FFFFFF)),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true, selected = false,
                        borderColor = FrostedBorder.copy(alpha = 0.55f), selectedBorderColor = Color.White,
                    ),
                    modifier = Modifier.testTag("queue_filter_only_similar"),
                )
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(queue, key = { idx, item -> "${idx}_${item.id}" }) { idx, item ->
                    val isCurrent = idx == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) Color(0x3DFFFFFF) else Color.Transparent)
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
                                color = Color.White,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD4E2EE),
                                maxLines = 1,
                            )
                        }
                        if (idx > 0) {
                            AnimatedGlowIconButton(onClick = { onMove(idx, idx - 1) }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < queue.lastIndex) {
                            AnimatedGlowIconButton(onClick = { onMove(idx, idx + 1) }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (queue.size > 1) {
                            AnimatedGlowIconButton(onClick = { onRemove(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Quitar de la cola", tint = Color(0xFFD4E2EE), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
