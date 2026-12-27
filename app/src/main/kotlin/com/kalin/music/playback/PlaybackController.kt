package com.kalin.music.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.kalin.music.data.db.RepeatModeState
import com.kalin.music.data.db.SongEntity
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
 * sleep timer, and real-time audio session attachment for AudioFxEngine.
 */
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
                if (playbackState == Player.STATE_READY) {
                    attachFx()
                    syncPosition()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != 0) {
                    _state.update { it.copy(audioSessionId = audioSessionId) }
                    fxEngine.attachToSession(audioSessionId)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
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

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        errorMessage = error.localizedMessage ?: "No se pudo reproducir este archivo de audio.",
                    )
                }
            }
        })
    }

    private fun attachFx() {
        val sid = player.audioSessionId
        if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) {
            _state.update { it.copy(audioSessionId = sid) }
            fxEngine.attachToSession(sid)
        }
    }

    private fun SongEntity.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(uri))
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
        _state.update {
            it.copy(
                queue = songs,
                currentIndex = 0,
                currentSong = first,
                durationMs = first.durationMs,
                positionMs = 0L,
            )
        }
        player.setMediaItems(songs.map { it.toMediaItem() }, 0, 0L)
        player.prepare()
        player.playWhenReady = false
    }

    fun syncSongMetadata(songs: List<SongEntity>) {
        val map = songs.associateBy { it.id }
        _state.update { st ->
            val updatedQueue = st.queue.map { map[it.id] ?: it }
            val updatedCurrent = st.currentSong?.let { map[it.id] ?: it }
            st.copy(queue = updatedQueue, currentSong = updatedCurrent)
        }
    }

    fun playSong(song: SongEntity, queue: List<SongEntity> = _state.value.queue) {
        val effectiveQueue = if (queue.any { it.id == song.id }) queue else listOf(song) + queue
        val targetIndex = effectiveQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)

        val sameQueueIds = effectiveQueue.map { it.id } == _state.value.queue.map { it.id }
        _state.update {
            it.copy(
                queue = effectiveQueue,
                currentIndex = targetIndex,
                currentSong = song,
                durationMs = song.durationMs,
                positionMs = 0L,
                errorMessage = null,
            )
        }

        if (sameQueueIds && player.mediaItemCount == effectiveQueue.size) {
            player.seekTo(targetIndex, 0L)
        } else {
            player.setMediaItems(effectiveQueue.map { it.toMediaItem() }, targetIndex, 0L)
            player.prepare()
        }
        player.playWhenReady = true
        onSongStarted(song)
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
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
            val adj = if (existingIdx < insertAt) insertAt - 1 else insertAt
            current.add(adj, song)
            player.moveMediaItem(existingIdx, adj)
        } else {
            current.add(insertAt, song)
            player.addMediaItem(insertAt, song.toMediaItem())
        }
        _state.update { it.copy(queue = current) }
    }

    fun removeFromQueue(index: Int) {
        val q = _state.value.queue.toMutableList()
        if (index !in q.indices || q.size <= 1) return
        q.removeAt(index)
        player.removeMediaItem(index)
        val newIdx = player.currentMediaItemIndex.coerceIn(0, q.lastIndex)
        _state.update { it.copy(queue = q, currentIndex = newIdx, currentSong = q.getOrNull(newIdx)) }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val q = _state.value.queue.toMutableList()
        if (fromIndex !in q.indices || toIndex !in q.indices || fromIndex == toIndex) return
        val item = q.removeAt(fromIndex)
        q.add(toIndex, item)
        player.moveMediaItem(fromIndex, toIndex)
        _state.update {
            it.copy(
                queue = q,
                currentIndex = player.currentMediaItemIndex.coerceIn(0, q.lastIndex),
            )
        }
    }

    fun togglePlayPause() {
        if (_state.value.queue.isEmpty()) return
        if (player.playbackState == Player.STATE_IDLE) {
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
        if (_state.value.queue.isEmpty()) return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        } else {
            player.seekTo(0, 0L)
        }
        player.play()
    }

    fun skipPrevious() {
        if (_state.value.queue.isEmpty()) return
        if (player.currentPosition > 3500L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(_state.value.queue.lastIndex.coerceAtLeast(0), 0L)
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
        stopPositionUpdates()
        sleepJob?.cancel()
        fxEngine.release()
        player.release()
    }
}
