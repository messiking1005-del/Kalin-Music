package com.kalin.music.playback

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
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
 * Manages active ExoPlayer playback, queue manipulation, shuffle/repeat, speed/pitch,
 * sleep timer, lazy YouTube Music stream resolution, and AudioFxEngine attachment.
 */
@OptIn(UnstableApi::class)
class PlaybackController(
    context: Context,
    val fxEngine: AudioFxEngine,
    private val onSongStarted: (SongEntity) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var positionJob: Job? = null
    private var sleepJob: Job? = null
    private var resolveJob: Job? = null
    private var singleSourceMode = false
    private var currentClientName: String? = null
    private val failedClientsByVideo = mutableMapOf<String, MutableSet<String>>()

    init {
        player.repeatMode = Player.REPEAT_MODE_ALL
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    attachFx()
                    startPositionUpdates()
                } else {
                    stopPositionUpdates()
                    syncPosition()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        attachFx()
                        syncPosition()
                    }
                    Player.STATE_ENDED -> {
                        if (singleSourceMode) {
                            handleSingleSourceEnded()
                        }
                    }
                    else -> Unit
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != 0) {
                    _state.update { it.copy(audioSessionId = audioSessionId) }
                    fxEngine.attachToSession(audioSessionId)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (singleSourceMode) return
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
                val song = _state.value.currentSong
                val ytId = song?.let { YouTubeMusicClient.extractVideoId(it.uri) }
                if (ytId != null) {
                    val failed = failedClientsByVideo.getOrPut(ytId) { mutableSetOf() }
                    currentClientName?.let(failed::add)
                    if (failed.size < 4) {
                        YouTubeMusicClient.invalidateStream(ytId)
                        playYouTubeTrack(song, forceRefresh = true, excludeClients = failed.toSet())
                        return
                    }
                }
                val cause = error.cause
                val friendlyError = when {
                    cause is HttpDataSource.InvalidResponseCodeException ->
                        "YouTube rechazó el audio (HTTP ${cause.responseCode}). Intenta otra versión o revisa tu VPN."
                    cause is HttpDataSource.HttpDataSourceException ->
                        "Error de red al cargar el audio (${cause.message ?: "conexión"}). Revisa tu internet."
                    else ->
                        error.localizedMessage ?: "No se pudo reproducir este archivo de audio."
                }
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

    private fun handleSingleSourceEnded() {
        val st = _state.value
        if (!st.autoplayQueue || st.queue.isEmpty()) return
        when (st.repeatMode) {
            RepeatModeState.ONE -> {
                player.seekTo(0L)
                player.play()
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

        resolveJob?.cancel()
        _state.update {
            it.copy(
                queue = effectiveQueue,
                currentIndex = targetIndex,
                currentSong = song,
                durationMs = song.durationMs,
                positionMs = 0L,
                isResolvingStream = false,
                errorMessage = null,
            )
        }

        if (YouTubeMusicClient.extractVideoId(song.uri) != null) {
            singleSourceMode = true
            val vid = YouTubeMusicClient.extractVideoId(song.uri)
            if (vid != null) failedClientsByVideo.remove(vid)
            playYouTubeTrack(song, forceRefresh = false, excludeClients = emptySet())
            return
        }

        if (queueHasYt) {
            singleSourceMode = true
            player.setMediaItem(song.toMediaItem())
            player.prepare()
            player.playWhenReady = true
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
        player.playWhenReady = true
        onSongStarted(song)
    }

    private fun playYouTubeTrack(
        song: SongEntity,
        forceRefresh: Boolean,
        excludeClients: Set<String> = emptySet(),
    ) {
        val videoId = YouTubeMusicClient.extractVideoId(song.uri) ?: return
        resolveJob?.cancel()
        player.stop()
        _state.update {
            it.copy(
                isPlaying = false,
                isResolvingStream = true,
                errorMessage = null,
            )
        }
        resolveJob = scope.launch {
            val result = YouTubeMusicClient.resolveAudioStream(
                videoId = videoId,
                forceRefresh = forceRefresh,
                excludeClients = excludeClients,
            )
            result.onSuccess { stream ->
                currentClientName = stream.clientName
                val enriched = song.copy(
                    formatLabel = stream.formatLabel,
                    sampleRateHz = stream.sampleRateHz,
                    bitrateKbps = stream.bitrateKbps,
                )
                _state.update { st ->
                    st.copy(
                        isResolvingStream = false,
                        currentSong = if (st.currentSong?.id == song.id) enriched else st.currentSong,
                        queue = st.queue.map { if (it.id == song.id) enriched else it },
                    )
                }
                val httpFactory = DefaultHttpDataSource.Factory()
                    .setUserAgent(stream.userAgent)
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(12_000)
                    .setReadTimeoutMs(20_000)
                    .setDefaultRequestProperties(
                        mapOf(
                            "Accept" to "*/*",
                            "Accept-Language" to "es-419,es;q=0.9,en;q=0.5",
                            "Origin" to "https://www.youtube.com",
                            "Referer" to "https://www.youtube.com/",
                        )
                    )
                val mediaItem = enriched.toMediaItem(overrideUri = stream.url)
                val mediaSource = if (stream.isHls) {
                    HlsMediaSource.Factory(httpFactory).createMediaSource(mediaItem)
                } else {
                    ProgressiveMediaSource.Factory(httpFactory).createMediaSource(mediaItem)
                }
                player.setMediaSource(mediaSource)
                player.prepare()
                player.playWhenReady = true
                onSongStarted(enriched)
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isResolvingStream = false,
                        isPlaying = false,
                        errorMessage = err.message ?: "No se pudo obtener el audio de YouTube Music.",
                    )
                }
            }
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

    fun togglePlayPause() {
        val st = _state.value
        if (st.queue.isEmpty() || st.isResolvingStream) return
        if (st.errorMessage != null && st.currentSong != null) {
            playSong(st.currentSong, st.queue)
            return
        }
        if (player.playbackState == Player.STATE_IDLE) {
            val cur = st.currentSong
            if (cur != null && YouTubeMusicClient.extractVideoId(cur.uri) != null) {
                playYouTubeTrack(cur, forceRefresh = false)
                return
            }
            player.prepare()
        }
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        if (singleSourceMode) {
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
        if (player.currentPosition > 3500L) {
            player.seekTo(0L)
            player.play()
            return
        }
        if (singleSourceMode) {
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
                    player.pause()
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
        val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: _state.value.currentSong?.durationMs ?: 0L
        val pos = player.currentPosition.coerceIn(0L, dur.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = pos, durationMs = dur) }
    }

    fun release() {
        resolveJob?.cancel()
        stopPositionUpdates()
        sleepJob?.cancel()
        fxEngine.release()
        player.release()
    }
}
