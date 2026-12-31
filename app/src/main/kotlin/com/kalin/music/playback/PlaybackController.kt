package com.kalin.music.playback

import android.content.Context
import android.net.Uri
import android.webkit.WebView
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.kalin.music.data.db.RepeatModeState
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.online.YouTubeMusicClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class PlaybackUiState(
    val currentSong: SongEntity? = null,
    val queue: List<SongEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isResolvingStream: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.ALL,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val sleepTimerMinutesRemaining: Int = 0,
    val sleepTimerEndMs: Long = 0L,
    val audioSessionId: Int = 0,
    val skipSilenceEnabled: Boolean = false,
    val crossfadeSeconds: Int = 2,
    val autoplayQueue: Boolean = true,
    val errorMessage: String? = null,
)

/**
 * Controlador híbrido de reproducción:
 * - Pistas `ytmusic://`: reproductor oficial YouTube IFrame Player API (`YouTubeEmbedPlayer`).
 * - Archivos locales, muestras integradas WAV y streams externos autorizados (Audius): ExoPlayer.
 *
 * Nunca muestra `isPlaying = true` si el reproductor real no está reproduciendo audio.
 */
@OptIn(UnstableApi::class)
class PlaybackController(
    context: Context,
    val fxEngine: AudioFxEngine,
    private val onSongStarted: (SongEntity) -> Unit,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val trackSelector: DefaultTrackSelector = DefaultTrackSelector(appContext).apply {
        parameters = buildUponParameters()
            // Reproducción estrictamente solo audio: desactiva decodificación de video
            // y prioriza siempre el bitrate de audio más alto disponible.
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .setForceHighestSupportedBitrate(true)
            .setAllowMultipleAdaptiveSelections(true)
            .build()
    }

    private val loadControl: DefaultLoadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            /* minBufferMs = */ 30_000,
            /* maxBufferMs = */ 120_000,
            /* bufferForPlaybackMs = */ 1_500,
            /* bufferForPlaybackAfterRebufferMs = */ 3_000,
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    private val renderersFactory: DefaultRenderersFactory = DefaultRenderersFactory(appContext)
        .setEnableAudioTrackPlaybackParams(true)

    private val player: ExoPlayer = ExoPlayer.Builder(appContext, renderersFactory)
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            true,
        )
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var positionJob: Job? = null
    private var sleepJob: Job? = null
    private var volumeFadeJob: Job? = null
    private var isVolumeFading: Boolean = false
    private var ytVolume: Int = 100
    private var singleSourceMode = false
    private var isUsingYouTubeEmbed = false
    private var activeYouTubeVideoId: String? = null
    private var ytPositionMs: Long = 0L
    private var ytDurationMs: Long = 0L
    private var ytIsPlaying: Boolean = false
    private var ytStartedReportedForId: String? = null

    private val youTubePlayer = YouTubeEmbedPlayer(
        callbacks = object : YouTubeEmbedPlayer.Callbacks {
            override fun onPlaybackState(videoId: String, isPlaying: Boolean, isBuffering: Boolean) {
                if (!isUsingYouTubeEmbed || activeYouTubeVideoId != videoId) return
                ytIsPlaying = isPlaying
                if (isPlaying || isBuffering) {
                    KalinPlaybackService.ensureStarted(appContext)
                }
                _state.update {
                    it.copy(
                        isPlaying = isPlaying,
                        isResolvingStream = isBuffering,
                        errorMessage = if (isPlaying || isBuffering) null else it.errorMessage,
                    )
                }
                if (isPlaying && ytStartedReportedForId != videoId) {
                    ytStartedReportedForId = videoId
                    _state.value.currentSong?.let(onSongStarted)
                }
            }

            override fun onProgress(videoId: String, positionMs: Long, durationMs: Long) {
                if (!isUsingYouTubeEmbed || activeYouTubeVideoId != videoId) return
                val resolvedDur = if (durationMs > 0L) durationMs else _state.value.durationMs
                ytPositionMs = positionMs.coerceIn(0L, resolvedDur.coerceAtLeast(positionMs))
                ytDurationMs = resolvedDur
                _state.update {
                    it.copy(
                        positionMs = ytPositionMs,
                        durationMs = resolvedDur,
                        isResolvingStream = if (ytIsPlaying) false else it.isResolvingStream,
                    )
                }
            }

            override fun onEnded(videoId: String) {
                if (!isUsingYouTubeEmbed || activeYouTubeVideoId != videoId) return
                ytIsPlaying = false
                _state.update { it.copy(isPlaying = false, isResolvingStream = false) }
                handleSingleSourceEnded()
            }

            override fun onError(videoId: String, message: String) {
                if (!isUsingYouTubeEmbed || activeYouTubeVideoId != videoId) return
                ytIsPlaying = false
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isResolvingStream = false,
                        errorMessage = message,
                    )
                }
            }
        },
    )

    init {
        player.repeatMode = Player.REPEAT_MODE_ALL
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isUsingYouTubeEmbed) return
                _state.update {
                    it.copy(
                        isPlaying = isPlaying,
                        isResolvingStream = if (isPlaying) false else it.isResolvingStream,
                    )
                }
                if (isPlaying) {
                    KalinPlaybackService.ensureStarted(appContext)
                    attachFx()
                    startPositionUpdates()
                } else {
                    stopPositionUpdates()
                    syncPosition()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (isUsingYouTubeEmbed) return
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        _state.update { it.copy(isResolvingStream = player.playWhenReady) }
                    }
                    Player.STATE_READY -> {
                        _state.update { it.copy(isResolvingStream = false) }
                        attachFx()
                        syncPosition()
                    }
                    Player.STATE_ENDED -> {
                        _state.update { it.copy(isResolvingStream = false, isPlaying = false) }
                        if (singleSourceMode) {
                            handleSingleSourceEnded()
                        }
                    }
                    Player.STATE_IDLE -> {
                        _state.update { it.copy(isResolvingStream = false) }
                    }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != 0) {
                    _state.update { it.copy(audioSessionId = audioSessionId) }
                    fxEngine.attachToSession(audioSessionId)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (singleSourceMode || isUsingYouTubeEmbed) return
                val idx = player.currentMediaItemIndex
                val q = _state.value.queue
                val song = q.getOrNull(idx)
                _state.update {
                    it.copy(
                        currentIndex = idx,
                        currentSong = song,
                        positionMs = 0L,
                        durationMs = song?.durationMs ?: player.duration.coerceAtLeast(0L),
                        errorMessage = null,
                    )
                }
                if (song != null) onSongStarted(song)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (isUsingYouTubeEmbed) return
                val friendlyError = mapExoPlayerError(error)
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isResolvingStream = false,
                        errorMessage = friendlyError,
                    )
                }
            }
        })
    }

    fun attachYouTubeWebView(context: Context): WebView =
        youTubePlayer.attachWebView(context)

    private fun mapExoPlayerError(error: PlaybackException): String {
        val cause = error.cause
        return when {
            cause is HttpDataSource.InvalidResponseCodeException -> when (cause.responseCode) {
                401, 403 -> "Error de autenticación: el servidor rechazó el acceso al audio (HTTP ${cause.responseCode})."
                404, 410 -> "Canción no disponible: el archivo de audio ya no está disponible (HTTP ${cause.responseCode})."
                408, 504 -> "Tiempo de espera agotado: el servidor de audio no respondió a tiempo (HTTP ${cause.responseCode})."
                429 -> "Restricción de YouTube: demasiadas solicitudes desde esta conexión (HTTP 429)."
                else -> "Error al iniciar la reproducción: respuesta inesperada del servidor (HTTP ${cause.responseCode})."
            }
            cause is SocketTimeoutException || error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                "Tiempo de espera agotado: el audio tardó demasiado en responder. Revisa tu conexión."
            cause is UnknownHostException || error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ->
                "Error de conexión: no hay conexión estable para cargar esta canción."
            cause is HttpDataSource.HttpDataSourceException ->
                "Error de conexión: no se pudo leer el flujo de audio."
            error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                "Canción no disponible: no se encontró el archivo de audio en el dispositivo."
            else ->
                "Error al iniciar la reproducción: ${error.localizedMessage ?: "formato o fuente no compatible."}"
        }
    }

    private fun handleSingleSourceEnded() {
        val st = _state.value
        if (!st.autoplayQueue || st.queue.isEmpty()) return
        when (st.repeatMode) {
            RepeatModeState.ONE -> {
                if (isUsingYouTubeEmbed) {
                    activeYouTubeVideoId?.let { vid ->
                        youTubePlayer.seekTo(0L)
                        youTubePlayer.play()
                        ytPositionMs = 0L
                        _state.update { it.copy(positionMs = 0L) }
                    }
                } else {
                    player.seekTo(0L)
                    player.play()
                }
            }
            RepeatModeState.ALL -> skipNext()
            RepeatModeState.OFF -> {
                if (st.currentIndex < st.queue.lastIndex) skipNext()
            }
        }
    }

    private fun attachFx() {
        val sid = player.audioSessionId
        if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) {
            _state.update { it.copy(audioSessionId = sid) }
            fxEngine.attachToSession(sid)
        }
    }

    private fun SongEntity.toMediaItem(overrideUri: String = uri): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(overrideUri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .build()
            )
            .build()

    fun loadInitialQueue(songs: List<SongEntity>) {
        if (_state.value.queue.isNotEmpty() || songs.isEmpty()) return
        val first = songs.first()
        val hasYt = songs.any { YouTubeMusicClient.extractVideoId(it.uri) != null }
        singleSourceMode = hasYt
        _state.update {
            it.copy(
                queue = songs,
                currentIndex = 0,
                currentSong = first,
                durationMs = first.durationMs,
                positionMs = 0L,
            )
        }
        if (!hasYt) {
            player.setMediaItems(songs.map { it.toMediaItem() }, 0, 0L)
            player.prepare()
            player.playWhenReady = false
        }
    }

    fun syncSongMetadata(songs: List<SongEntity>) {
        val map = songs.associateBy { it.id }
        _state.update { st ->
            val updatedQueue = st.queue.map { qSong ->
                val db = map[qSong.id]
                if (db != null) qSong.copy(
                    liked = db.liked,
                    playCount = db.playCount,
                    lastPlayedAt = db.lastPlayedAt,
                    lyricsOffsetMs = db.lyricsOffsetMs,
                ) else qSong
            }
            val updatedCurrent = st.currentSong?.let { cur ->
                val db = map[cur.id]
                if (db != null) cur.copy(
                    liked = db.liked,
                    playCount = db.playCount,
                    lastPlayedAt = db.lastPlayedAt,
                    lyricsOffsetMs = db.lyricsOffsetMs,
                ) else cur
            }
            st.copy(queue = updatedQueue, currentSong = updatedCurrent)
        }
    }

    fun playSong(song: SongEntity, queue: List<SongEntity> = _state.value.queue) {
        val effectiveQueue = if (queue.any { it.id == song.id }) queue else listOf(song) + queue
        val targetIndex = effectiveQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        val queueHasYt = effectiveQueue.any { YouTubeMusicClient.extractVideoId(it.uri) != null }
        val sameQueueIds = effectiveQueue.map { it.id } == _state.value.queue.map { it.id }
        val ytVideoId = YouTubeMusicClient.extractVideoId(song.uri)

        _state.update {
            it.copy(
                queue = effectiveQueue,
                currentIndex = targetIndex,
                currentSong = song,
                durationMs = song.durationMs,
                positionMs = 0L,
                isPlaying = false,
                isResolvingStream = ytVideoId != null,
                errorMessage = null,
            )
        }

        if (ytVideoId != null) {
            singleSourceMode = true
            playYouTubeTrack(ytVideoId)
            return
        }

        // Volviendo a reproducción local / WAV / stream externo autorizado con ExoPlayer
        stopYouTubeIfActive()
        if (queueHasYt) {
            singleSourceMode = true
            KalinPlaybackService.ensureStarted(appContext)
            player.setMediaItem(song.toMediaItem())
            player.prepare()
            volumeFadeJob?.cancel()
            isVolumeFading = false
            player.volume = 0f
            player.playWhenReady = true
            fadeInExoPlayer(durationMs = 360L)
            onSongStarted(song)
            return
        }

        singleSourceMode = false
        if (sameQueueIds && player.mediaItemCount == effectiveQueue.size) {
            player.seekTo(targetIndex, 0L)
        } else {
            player.setMediaItems(effectiveQueue.map { it.toMediaItem() }, targetIndex, 0L)
            player.prepare()
        }
        KalinPlaybackService.ensureStarted(appContext)
        volumeFadeJob?.cancel()
        isVolumeFading = false
        player.volume = 0f
        player.playWhenReady = true
        fadeInExoPlayer(durationMs = 360L)
        onSongStarted(song)
    }

    private fun playYouTubeTrack(videoId: String) {
        volumeFadeJob?.cancel()
        isVolumeFading = false
        ytVolume = 100
        stopPositionUpdates()
        player.stop()
        isUsingYouTubeEmbed = true
        activeYouTubeVideoId = videoId
        ytPositionMs = 0L
        ytDurationMs = _state.value.currentSong?.durationMs ?: 0L
        ytIsPlaying = false
        ytStartedReportedForId = null
        _state.update {
            it.copy(
                isPlaying = false,
                isResolvingStream = true,
                positionMs = 0L,
                durationMs = ytDurationMs,
                errorMessage = null,
            )
        }
        KalinPlaybackService.ensureStarted(appContext)
        youTubePlayer.loadAndPlay(videoId = videoId, speed = _state.value.speed)
    }

    private fun stopYouTubeIfActive() {
        if (isUsingYouTubeEmbed || activeYouTubeVideoId != null) {
            youTubePlayer.stop()
            isUsingYouTubeEmbed = false
            activeYouTubeVideoId = null
            ytIsPlaying = false
            ytPositionMs = 0L
            ytDurationMs = 0L
            ytStartedReportedForId = null
        }
    }

    fun playNextInQueue(song: SongEntity) {
        val current = _state.value.queue.toMutableList()
        if (current.isEmpty()) {
            playSong(song, listOf(song))
            return
        }
        val insertAt = (_state.value.currentIndex + 1).coerceIn(0, current.size)
        val existingIdx = current.indexOfFirst { it.id == song.id }
        if (existingIdx == _state.value.currentIndex) return

        val needsSingle = singleSourceMode || YouTubeMusicClient.extractVideoId(song.uri) != null
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
            val adj = if (existingIdx < insertAt) insertAt - 1 else insertAt
            current.add(adj, song)
            if (!needsSingle && player.mediaItemCount == current.size) {
                player.moveMediaItem(existingIdx, adj)
            }
        } else {
            current.add(insertAt, song)
            if (!needsSingle && player.mediaItemCount == current.size - 1) {
                player.addMediaItem(insertAt, song.toMediaItem())
            }
        }
        singleSourceMode = needsSingle
        _state.update { it.copy(queue = current) }
    }

    /**
     * Reemplaza únicamente las canciones posteriores a la pista actual con sugerencias
     * del mismo género/estilo sin interrumpir ni reiniciar la reproducción en curso.
     */
    fun replaceUpcomingWithSuggestions(forSongId: String, suggestions: List<SongEntity>) {
        val st = _state.value
        if (st.currentSong?.id != forSongId || suggestions.isEmpty()) return
        val keepCount = (st.currentIndex + 1).coerceIn(0, st.queue.size)
        val prefix = st.queue.take(keepCount)
        val prefixIds = prefix.mapTo(mutableSetOf()) { it.id }
        val freshUpcoming = suggestions
            .filter { it.id !in prefixIds }
            .distinctBy { it.id }
        if (freshUpcoming.isEmpty()) return

        val updatedQueue = prefix + freshUpcoming
        val needsSingle = singleSourceMode ||
            updatedQueue.any { YouTubeMusicClient.extractVideoId(it.uri) != null }
        if (!needsSingle && player.mediaItemCount >= keepCount) {
            if (player.mediaItemCount > keepCount) {
                player.removeMediaItems(keepCount, player.mediaItemCount)
            }
            player.addMediaItems(freshUpcoming.map { it.toMediaItem() })
        }
        singleSourceMode = needsSingle
        _state.update { it.copy(queue = updatedQueue) }
    }

    /**
     * Agrega más sugerencias del mismo estilo al final de la cola actual sin interrumpir audio.
     */
    fun appendSuggestions(suggestions: List<SongEntity>) {
        if (suggestions.isEmpty()) return
        val st = _state.value
        val existingIds = st.queue.mapTo(mutableSetOf()) { it.id }
        val toAdd = suggestions
            .filter { it.id !in existingIds }
            .distinctBy { it.id }
        if (toAdd.isEmpty()) return

        val needsSingle = singleSourceMode ||
            toAdd.any { YouTubeMusicClient.extractVideoId(it.uri) != null }
        if (!needsSingle) {
            player.addMediaItems(toAdd.map { it.toMediaItem() })
        }
        singleSourceMode = needsSingle
        _state.update { it.copy(queue = it.queue + toAdd) }
    }

    /** Agrega una canción al final de la cola actual sin interrumpir el audio. */
    fun addToEndOfQueue(song: SongEntity) {
        val st = _state.value
        if (st.queue.isEmpty()) {
            playSong(song, listOf(song))
            return
        }
        if (st.queue.any { it.id == song.id }) return
        val needsSingle = singleSourceMode || YouTubeMusicClient.extractVideoId(song.uri) != null
        if (!needsSingle) {
            player.addMediaItem(song.toMediaItem())
        }
        singleSourceMode = needsSingle
        _state.update { it.copy(queue = it.queue + song) }
    }

    /** Reemplaza la canción en la posición actual (p. ej. al revertir a la versión original). */
    fun replaceCurrentSongVersion(targetSong: SongEntity) {
        val st = _state.value
        if (st.queue.isEmpty() || st.currentIndex !in st.queue.indices) {
            playSong(targetSong, listOf(targetSong))
            return
        }
        val updatedQueue = st.queue.toMutableList()
        updatedQueue[st.currentIndex] = targetSong
        playSong(targetSong, updatedQueue)
    }

    fun removeFromQueue(index: Int) {
        val q = _state.value.queue.toMutableList()
        if (index !in q.indices || q.size <= 1) return
        val wasCurrent = index == _state.value.currentIndex
        q.removeAt(index)
        val newIdx = when {
            index < _state.value.currentIndex -> _state.value.currentIndex - 1
            else -> _state.value.currentIndex.coerceIn(0, q.lastIndex)
        }
        if (!singleSourceMode && player.mediaItemCount == q.size + 1) {
            player.removeMediaItem(index)
        }
        _state.update { it.copy(queue = q, currentIndex = newIdx, currentSong = q.getOrNull(newIdx)) }
        if (wasCurrent && singleSourceMode) {
            q.getOrNull(newIdx)?.let { playSong(it, q) }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val q = _state.value.queue.toMutableList()
        if (fromIndex !in q.indices || toIndex !in q.indices || fromIndex == toIndex) return
        val currentId = _state.value.currentSong?.id
        val item = q.removeAt(fromIndex)
        q.add(toIndex, item)
        if (!singleSourceMode && player.mediaItemCount == q.size) {
            player.moveMediaItem(fromIndex, toIndex)
        }
        val newIdx = q.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        _state.update { it.copy(queue = q, currentIndex = newIdx) }
    }

    /**
     * Filtra únicamente las canciones próximas en la cola (después de currentIndex)
     * sin interrumpir ni reiniciar la reproducción en curso.
     * Devuelve la cantidad de canciones eliminadas.
     */
    fun filterUpcomingQueue(keepPredicate: (SongEntity) -> Boolean): Int {
        val st = _state.value
        if (st.queue.isEmpty() || st.currentIndex < 0) return 0
        val keepCount = (st.currentIndex + 1).coerceIn(0, st.queue.size)
        val prefix = st.queue.take(keepCount)
        val upcoming = st.queue.drop(keepCount)
        val filteredUpcoming = upcoming.filter(keepPredicate)
        val removed = upcoming.size - filteredUpcoming.size
        if (removed <= 0) return 0

        val updatedQueue = prefix + filteredUpcoming
        val needsSingle = singleSourceMode ||
            updatedQueue.any { YouTubeMusicClient.extractVideoId(it.uri) != null }
        if (!needsSingle && player.mediaItemCount >= keepCount) {
            if (player.mediaItemCount > keepCount) {
                player.removeMediaItems(keepCount, player.mediaItemCount)
            }
            if (filteredUpcoming.isNotEmpty()) {
                player.addMediaItems(filteredUpcoming.map { it.toMediaItem() })
            }
        }
        singleSourceMode = needsSingle
        _state.update { it.copy(queue = updatedQueue) }
        return removed
    }

    fun togglePlayPause() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        val currentYtId = st.currentSong?.let { YouTubeMusicClient.extractVideoId(it.uri) }
        if (st.isResolvingStream) {
            if (currentYtId != null && isUsingYouTubeEmbed) {
                cancelVolumeFade()
                youTubePlayer.pause()
                _state.update { it.copy(isResolvingStream = false, isPlaying = false) }
            }
            return
        }
        if (st.errorMessage != null && st.currentSong != null) {
            playSong(st.currentSong, st.queue)
            return
        }
        if (currentYtId != null) {
            if (!isUsingYouTubeEmbed || activeYouTubeVideoId != currentYtId) {
                playYouTubeTrack(currentYtId)
                return
            }
            if (ytIsPlaying) {
                fadeOutAndPauseYouTube(durationMs = 340L)
            } else {
                _state.update { it.copy(isResolvingStream = true, errorMessage = null) }
                fadeInAndPlayYouTube(durationMs = 420L)
            }
            return
        }
        if (player.playbackState == Player.STATE_IDLE) {
            player.prepare()
        }
        if (player.isPlaying) {
            fadeOutAndPauseExoPlayer(durationMs = 340L)
        } else {
            KalinPlaybackService.ensureStarted(appContext)
            fadeInAndPlayExoPlayer(durationMs = 420L)
        }
    }

    fun pauseIfPlaying() {
        val st = _state.value
        val currentYtId = st.currentSong?.let { YouTubeMusicClient.extractVideoId(it.uri) }
        if (currentYtId != null && isUsingYouTubeEmbed) {
            if (ytIsPlaying || st.isResolvingStream) {
                fadeOutAndPauseYouTube(durationMs = 280L)
            }
            return
        }
        if (player.isPlaying || player.playWhenReady) {
            fadeOutAndPauseExoPlayer(durationMs = 280L)
        }
    }

    private fun cancelVolumeFade() {
        volumeFadeJob?.cancel()
        volumeFadeJob = null
        isVolumeFading = false
    }

    private fun fadeOutAndPauseExoPlayer(durationMs: Long) {
        cancelVolumeFade()
        isVolumeFading = true
        val startVol = player.volume.coerceIn(0.05f, 1f)
        val steps = 16
        val stepDelay = (durationMs / steps).coerceAtLeast(12L)
        volumeFadeJob = scope.launch {
            for (i in 1..steps) {
                val p = i.toFloat() / steps.toFloat()
                // Curva suave cuadrática para que baje con naturalidad
                val v = startVol * (1f - p) * (1f - p)
                player.volume = v.coerceIn(0f, 1f)
                delay(stepDelay)
            }
            player.volume = 0f
            player.pause()
            isVolumeFading = false
        }
    }

    private fun fadeInAndPlayExoPlayer(durationMs: Long) {
        cancelVolumeFade()
        player.volume = 0f
        player.play()
        fadeInExoPlayer(durationMs)
    }

    private fun fadeInExoPlayer(durationMs: Long) {
        isVolumeFading = true
        val startVol = player.volume.coerceIn(0f, 0.9f)
        val steps = 18
        val stepDelay = (durationMs / steps).coerceAtLeast(12L)
        volumeFadeJob = scope.launch {
            for (i in 1..steps) {
                val p = i.toFloat() / steps.toFloat()
                val eased = 1f - (1f - p) * (1f - p)
                val v = startVol + (1f - startVol) * eased
                player.volume = v.coerceIn(0f, 1f)
                delay(stepDelay)
            }
            player.volume = 1f
            isVolumeFading = false
        }
    }

    private fun fadeOutAndPauseYouTube(durationMs: Long) {
        cancelVolumeFade()
        isVolumeFading = true
        val startVol = ytVolume.coerceIn(10, 100)
        val steps = 10
        val stepDelay = (durationMs / steps).coerceAtLeast(20L)
        volumeFadeJob = scope.launch {
            for (i in 1..steps) {
                val p = i.toFloat() / steps.toFloat()
                val v = (startVol * (1f - p) * (1f - p)).toInt().coerceIn(0, 100)
                ytVolume = v
                youTubePlayer.setVolume(v)
                delay(stepDelay)
            }
            ytVolume = 0
            youTubePlayer.setVolume(0)
            youTubePlayer.pause()
            isVolumeFading = false
        }
    }

    private fun fadeInAndPlayYouTube(durationMs: Long) {
        cancelVolumeFade()
        isVolumeFading = true
        ytVolume = 0
        youTubePlayer.setVolume(0)
        youTubePlayer.play()
        val steps = 12
        val stepDelay = (durationMs / steps).coerceAtLeast(20L)
        volumeFadeJob = scope.launch {
            for (i in 1..steps) {
                val p = i.toFloat() / steps.toFloat()
                val eased = 1f - (1f - p) * (1f - p)
                val v = (100f * eased).toInt().coerceIn(0, 100)
                ytVolume = v
                youTubePlayer.setVolume(v)
                delay(stepDelay)
            }
            ytVolume = 100
            youTubePlayer.setVolume(100)
            isVolumeFading = false
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        if (isUsingYouTubeEmbed) {
            ytPositionMs = clamped
            youTubePlayer.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
            return
        }
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        if (singleSourceMode || isUsingYouTubeEmbed) {
            val nextIdx = if (st.shuffleEnabled && st.queue.size > 1) {
                val others = st.queue.indices.filter { it != st.currentIndex }
                others.random()
            } else {
                (st.currentIndex + 1) % st.queue.size
            }
            playSong(st.queue[nextIdx], st.queue)
            return
        }
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        } else {
            player.seekTo(0, 0L)
        }
        player.play()
    }

    fun skipPrevious() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        val currentPos = if (isUsingYouTubeEmbed) ytPositionMs else player.currentPosition
        if (currentPos > 3500L) {
            seekTo(0L)
            if (isUsingYouTubeEmbed) {
                youTubePlayer.play()
            } else {
                player.play()
            }
            return
        }
        if (singleSourceMode || isUsingYouTubeEmbed) {
            val prevIdx = if (st.currentIndex > 0) st.currentIndex - 1 else st.queue.lastIndex
            playSong(st.queue[prevIdx], st.queue)
            return
        }
        if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(st.queue.lastIndex.coerceAtLeast(0), 0L)
        }
        player.play()
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        player.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        player.repeatMode = when (next) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        player.playbackParameters = PlaybackParameters(clamped, _state.value.pitch)
        youTubePlayer.setSpeed(clamped)
        _state.update { it.copy(speed = clamped) }
    }

    fun setPlaybackPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.75f, 1.5f)
        player.playbackParameters = PlaybackParameters(_state.value.speed, clamped)
        _state.update { it.copy(pitch = clamped) }
    }

    fun setSkipSilence(enabled: Boolean) {
        player.skipSilenceEnabled = enabled
        _state.update { it.copy(skipSilenceEnabled = enabled) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 10)
        _state.update { it.copy(crossfadeSeconds = clamped) }
        if (clamped == 0) {
            player.volume = 1f
        }
    }

    fun setAutoplayQueue(enabled: Boolean) {
        player.pauseAtEndOfMediaItems = !enabled
        _state.update { it.copy(autoplayQueue = enabled) }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutesRemaining = 0, sleepTimerEndMs = 0L) }
            return
        }
        val endMs = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepTimerMinutesRemaining = minutes, sleepTimerEndMs = endMs) }
        sleepJob = scope.launch {
            while (true) {
                val leftMs = endMs - System.currentTimeMillis()
                if (leftMs <= 0L) {
                    if (isUsingYouTubeEmbed) {
                        youTubePlayer.pause()
                    } else {
                        player.pause()
                    }
                    _state.update { it.copy(sleepTimerMinutesRemaining = 0, sleepTimerEndMs = 0L) }
                    break
                }
                val minsLeft = ((leftMs + 59_999L) / 60_000L).toInt()
                _state.update { it.copy(sleepTimerMinutesRemaining = minsLeft) }
                delay(15_000L)
            }
        }
    }

    private fun startPositionUpdates() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (true) {
                syncPosition()
                applyCrossfadeEnvelope()
                delay(120L)
            }
        }
    }

    private fun stopPositionUpdates() {
        positionJob?.cancel()
        positionJob = null
        player.volume = 1f
    }

    private fun applyCrossfadeEnvelope() {
        if (isUsingYouTubeEmbed || isVolumeFading) return
        val fadeSec = _state.value.crossfadeSeconds
        if (fadeSec <= 0 || !player.isPlaying) {
            if (player.volume != 1f) player.volume = 1f
            return
        }
        val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: return
        val fadeMs = (fadeSec * 1000L).coerceAtMost(dur / 3L)
        if (fadeMs <= 200L) {
            if (player.volume != 1f) player.volume = 1f
            return
        }
        val pos = player.currentPosition.coerceIn(0L, dur)
        val remaining = (dur - pos).coerceAtLeast(0L)
        val targetVol = when {
            pos < fadeMs -> (pos.toFloat() / fadeMs.toFloat()).coerceIn(0.12f, 1f)
            remaining < fadeMs -> (remaining.toFloat() / fadeMs.toFloat()).coerceIn(0.12f, 1f)
            else -> 1f
        }
        player.volume = targetVol
    }

    private fun syncPosition() {
        if (isUsingYouTubeEmbed) return
        val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: _state.value.currentSong?.durationMs ?: 0L
        val pos = player.currentPosition.coerceIn(0L, dur.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = pos, durationMs = dur) }
    }

    fun release() {
        cancelVolumeFade()
        stopPositionUpdates()
        sleepJob?.cancel()
        youTubePlayer.release()
        fxEngine.release()
        player.release()
    }
}
