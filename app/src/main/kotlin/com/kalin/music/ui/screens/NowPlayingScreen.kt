package com.kalin.music.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.RepeatModeState
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.data.lyrics.LrclibClient
import com.kalin.music.playback.PlaybackUiState
import com.kalin.music.ui.components.AnimatedAquaBackground
import com.kalin.music.ui.components.AnimatedGlassCircleButton
import com.kalin.music.ui.components.ArtworkImage
import com.kalin.music.ui.components.GlowingOutlinedText
import com.kalin.music.ui.components.formatDuration
import com.kalin.music.ui.theme.AquaBrightGlow
import com.kalin.music.ui.theme.ElectricCyan
import com.kalin.music.ui.theme.FrostedBorder
import com.kalin.music.ui.theme.FrostedGlassPill
import com.kalin.music.ui.theme.NeonAqua
import com.kalin.music.ui.theme.NeonPurple
import com.kalin.music.ui.theme.NeonPurpleGlow
import com.kalin.music.ui.theme.NeonRingCyan
import com.kalin.music.ui.theme.PlayerCoreNavy
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class PlayerPanelMode { ARTWORK, LYRICS, QUEUE }

@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    themeMode: ThemeMode,
    lyrics: LyricsEntity?,
    lyricsFontSizeSp: Float,
    vinylModeDefault: Boolean,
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
    var vinylMode by remember(vinylModeDefault) { mutableStateOf(vinylModeDefault) }
    var isDraggingWave by remember { mutableStateOf(false) }
    var waveDragFraction by remember { mutableFloatStateOf(0f) }

    val infinite = rememberInfiniteTransition(label = "player_anim")
    val spinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_spin",
    )
    val haloPulse by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "halo_pulse",
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase",
    )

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
        // Mismo fondo turquesa animado que todas las demás pantallas
        AnimatedAquaBackground(themeMode = themeMode)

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
                        tint = if (playback.speed != 1f) NeonAqua else Color.White,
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
                }
            }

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
                                val shape = if (vinylMode) CircleShape else RoundedCornerShape(26.dp)
                                // Halo luminoso turquesa detrás de la portada (igual a la imagen)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .aspectRatio(1f)
                                        .scale(if (playback.isPlaying) haloPulse else 0.94f + (haloPulse - 0.9f) * 0.45f)
                                        .clip(shape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    AquaBrightGlow.copy(alpha = 0.62f),
                                                    ElectricCyan.copy(alpha = 0.25f),
                                                    Color.Transparent,
                                                )
                                            )
                                        ),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.89f)
                                        .aspectRatio(1f)
                                        .shadow(
                                            elevation = 28.dp,
                                            shape = shape,
                                            ambientColor = AquaBrightGlow,
                                            spotColor = AquaBrightGlow,
                                        )
                                        .clip(shape)
                                        .border(
                                            width = if (vinylMode) 6.dp else 1.2.dp,
                                            color = if (vinylMode) Color(0xBB031F26) else FrostedBorder.copy(alpha = 0.45f),
                                            shape = shape,
                                        )
                                        .clickable { vinylMode = !vinylMode },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ArtworkImage(
                                        artworkUri = song.artworkUri,
                                        contentDescription = song.title,
                                        accentHex = song.accentHex,
                                        cornerRadius = if (vinylMode) 220.dp else 26.dp,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .rotate(if (vinylMode && playback.isPlaying) spinDeg else 0f),
                                    )
                                    if (vinylMode) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(PlayerCoreNavy)
                                                .border(2.5.dp, NeonAqua, CircleShape),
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
                                onSeek = { targetMs -> onSeek((targetMs - song.lyricsOffsetMs).coerceAtLeast(0L)) },
                                onFetchOnline = { onFetchLyrics(song) },
                                onAdjustOffset = { delta -> onAdjustLyricsOffset(song, delta) },
                            )
                        }

                        PlayerPanelMode.QUEUE -> {
                            QueuePanel(
                                queue = playback.queue,
                                currentIndex = playback.currentIndex,
                                onPlay = onPlayQueueItem,
                                onMove = onMoveQueueItem,
                                onRemove = onRemoveQueueItem,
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
                        glowColor = Color(0x8804303B),
                        strokeWidthDp = 1.9.dp,
                        glowRadius = 6f,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${song.album} • ${song.genre}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = Color(0xFFD9F7FA),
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
                wavePhase = wavePhase,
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
                Surface(
                    shape = CircleShape,
                    color = Color(0x3D043540),
                    modifier = Modifier.border(0.9.dp, FrostedBorder.copy(alpha = 0.55f), CircleShape),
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
                    onClick = onPrevious,
                    modifier = Modifier.testTag("player_prev_button"),
                )

                NeonRingPlayPauseButton(
                    isPlaying = playback.isPlaying,
                    isLoading = playback.isResolvingStream,
                    ringRotation = ringRotation,
                    pulse = haloPulse,
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("player_play_pause_button"),
                )

                GlowingOutlineSkipButton(
                    isNext = true,
                    contentDescription = "Siguiente pista",
                    onClick = onNext,
                    modifier = Modifier.testTag("player_next_button"),
                )
            }

            Spacer(Modifier.height(20.dp))

            // Barra inferior cápsula de vidrio esmerilado con los 5 iconos animados exactos
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = FrostedGlassPill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .border(
                        1.1.dp,
                        Brush.horizontalGradient(
                            listOf(
                                FrostedBorder.copy(alpha = 0.65f),
                                Color.White.copy(alpha = 0.3f),
                                FrostedBorder.copy(alpha = 0.65f),
                            )
                        ),
                        RoundedCornerShape(32.dp),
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
        targetValue = if (pressed) 0.85f else if (active) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "lyrics_circle_scale",
    )
    Box(
        modifier = modifier
            .size(52.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (active) Color(0x55FFFFFF) else Color(0x34FFFFFF))
            .border(1.1.dp, if (active) Color.White else FrostedBorder, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        LyricsNoteGlyph(color = Color.White, modifier = Modifier.size(24.dp))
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
    wavePhase: Float,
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

        for (i in 0 until barCount) {
            val base = barHeights[i]
            val distFromHead = abs(i - activeIdx)
            val animBoost = if (isPlaying) {
                val pulse = 0.84f + 0.18f * sin(wavePhase + i * 0.55f)
                val headBoost = if (distFromHead <= 3) 1.0f + (0.30f * (1f - distFromHead / 4f)) else 1f
                pulse * headBoost
            } else {
                0.94f + 0.06f * sin(wavePhase * 0.7f + i * 0.42f)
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
    ringRotation: Float,
    pulse: Float,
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
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val haloScale = if (isPlaying) pulse else 0.94f + (pulse - 0.9f) * 0.55f

            // Resplandor exterior púrpura-cian pulsante
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonPurpleGlow.copy(alpha = 0.72f),
                        NeonRingCyan.copy(alpha = 0.35f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r * 1.02f * haloScale,
                ),
                center = center,
                radius = r * 1.02f * haloScale,
            )

            // Núcleo circular azul oscuro metálico
            drawCircle(
                color = PlayerCoreNavy,
                radius = r * 0.68f,
                center = center,
            )

            // Anillos concéntricos neón giratorios (siempre activos; más rápidos al reproducir)
            rotate(degrees = if (isPlaying || isLoading) ringRotation else ringRotation * 0.35f, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to NeonPurpleGlow,
                            0.28f to NeonPurple,
                            0.52f to NeonRingCyan,
                            0.76f to Color(0xFFE879F9),
                            1.0f to NeonPurpleGlow,
                        ),
                        center = center,
                    ),
                    radius = r * 0.72f,
                    center = center,
                    style = Stroke(width = 4.2.dp.toPx()),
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
                rotate(degrees = ringRotation * 2f, pivot = center) {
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 500f),
        label = "skip_scale",
    )

    Box(
        modifier = modifier
            .size(58.dp)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(36.dp)) {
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
            drawPath(tri, color = ElectricCyan.copy(alpha = 0.5f), style = glowStroke)
            drawLine(ElectricCyan.copy(alpha = 0.5f), Offset(barX, h * 0.18f), Offset(barX, h * 0.82f), strokeWidth = 5.5.dp.toPx(), cap = StrokeCap.Round)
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
            active -> 1.14f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
        label = "pill_icon_scale",
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content(if (active) NeonAqua else Color.White.copy(alpha = 0.9f))
    }
}

@Composable
private fun LyricsPanel(
    song: SongEntity,
    lyrics: LyricsEntity?,
    positionMs: Long,
    fontSizeSp: Float,
    isFetching: Boolean,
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
                text = lyrics?.source ?: "Sin letras todavía",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFD9F7FA),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = false,
                    onClick = { onAdjustOffset(-250) },
                    label = { Text("-0.25s", style = MaterialTheme.typography.labelSmall, color = Color.White) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color(0x36FFFFFF)),
                )
                Text(
                    text = String.format(Locale.US, "%+.2fs", song.lyricsOffsetMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
                FilterChip(
                    selected = false,
                    onClick = { onAdjustOffset(250) },
                    label = { Text("+0.25s", style = MaterialTheme.typography.labelSmall, color = Color.White) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color(0x36FFFFFF)),
                )
                IconButton(onClick = onFetchOnline, enabled = !isFetching) {
                    if (isFetching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Buscar letras en LRCLib", tint = Color.White)
                    }
                }
            }
        }

        if (lines.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No hay letras sincronizadas guardadas para esta canción.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFD9F7FA),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onFetchOnline) {
                        Text("Buscar en LRCLib", color = Color.White)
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
                        GlowingOutlinedText(
                            text = line.text,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp + 8f).sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            fillColor = Color.White,
                            glowColor = NeonAqua,
                            strokeWidthDp = 1.6.dp,
                            glowRadius = 12f,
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
                            color = Color.White.copy(alpha = 0.48f),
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
    onPlay: (SongEntity) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0x47053540),
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, FrostedBorder.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "A continuación (${queue.size})",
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
                                color = Color(0xFFD9F7FA),
                                maxLines = 1,
                            )
                        }
                        if (idx > 0) {
                            IconButton(onClick = { onMove(idx, idx - 1) }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < queue.lastIndex) {
                            IconButton(onClick = { onMove(idx, idx + 1) }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (queue.size > 1) {
                            IconButton(onClick = { onRemove(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Quitar de la cola", tint = Color(0xFFD9F7FA), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
