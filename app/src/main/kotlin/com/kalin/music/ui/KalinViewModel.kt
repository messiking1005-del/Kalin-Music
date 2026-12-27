package com.kalin.music.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kalin.music.KalinMusicApp
import com.kalin.music.data.db.EqPresetEntity
import com.kalin.music.data.db.LibraryFilter
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.PlaylistWithSongs
import com.kalin.music.data.db.SearchHistoryEntity
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.db.SortOption
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.data.prefs.UserSettings
import com.kalin.music.playback.AudioFxState
import com.kalin.music.playback.PlaybackUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class KalinViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as KalinMusicApp
    private val repository = app.repository
    val playbackController = app.playbackController
    val fxEngine = app.fxEngine

    val allSongs: StateFlow<List<SongEntity>> = repository.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedSongs: StateFlow<List<SongEntity>> = repository.likedSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSongs: StateFlow<List<SongEntity>> = repository.recentSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topSongs: StateFlow<List<SongEntity>> = repository.topSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistsWithSongs: StateFlow<List<PlaylistWithSongs>> = repository.playlistsWithSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eqPresets: StateFlow<List<EqPresetEntity>> = repository.eqPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lyricsCount: StateFlow<Int> = repository.lyricsCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val userSettings: StateFlow<UserSettings> = repository.userSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state
    val fxState: StateFlow<AudioFxState> = fxEngine.state

    private val _selectedHomeMood = MutableStateFlow("All")
    val selectedHomeMood: StateFlow<String> = _selectedHomeMood.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.SONGS)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.TITLE)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _isScanningLocal = MutableStateFlow(false)
    val isScanningLocal: StateFlow<Boolean> = _isScanningLocal.asStateFlow()

    private val _isFetchingLyrics = MutableStateFlow(false)
    val isFetchingLyrics: StateFlow<Boolean> = _isFetchingLyrics.asStateFlow()

    private val _samplesSizeBytes = MutableStateFlow(0L)
    val samplesSizeBytes: StateFlow<Long> = _samplesSizeBytes.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val currentLyrics: StateFlow<LyricsEntity?> = playbackState
        .flatMapLatest { st ->
            val songId = st.currentSong?.id
            if (songId != null) repository.observeLyrics(songId) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            repository.initializeLibraryIfNeeded()
            _samplesSizeBytes.value = repository.getSamplesDiskBytes()
            val saved = repository.userSettings.first()
            fxEngine.updateState(
                enabled = saved.eqEnabled,
                presetId = saved.activePresetId,
                bandLevelsMb = saved.bandLevels,
                bassBoostStrength = saved.bassBoost,
                loudnessGainMb = saved.loudnessGainMb,
                reverbPreset = saved.reverbPreset,
            )
            // Keep playback queue metadata synced with Room likes/play counts/lyrics offsets
            launch {
                repository.allSongs.collect { songs ->
                    if (songs.isNotEmpty() && playbackState.value.queue.isEmpty()) {
                        playbackController.loadInitialQueue(songs)
                    } else {
                        playbackController.syncSongMetadata(songs)
                    }
                }
            }
        }
    }

    fun setHomeMood(mood: String) {
        _selectedHomeMood.value = mood
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun submitSearch(query: String) {
        _searchQuery.value = query
        if (query.isNotBlank()) {
            viewModelScope.launch { repository.recordSearch(query) }
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch { repository.deleteSearch(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            _snackbarMessage.emit("Search history cleared")
        }
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun playSong(song: SongEntity, queue: List<SongEntity> = allSongs.value) {
        playbackController.playSong(song, queue)
    }

    fun playAll(songs: List<SongEntity>, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val list = if (shuffle) songs.shuffled() else songs
        playbackController.playSong(list.first(), list)
    }

    fun playNextInQueue(song: SongEntity) {
        playbackController.playNextInQueue(song)
        _snackbarMessage.tryEmit("Queued \"${song.title}\" to play next")
    }

    fun toggleLike(song: SongEntity) {
        viewModelScope.launch {
            repository.toggleLike(song.id, song.liked)
        }
    }

    fun scanDeviceMusic() {
        if (_isScanningLocal.value) return
        viewModelScope.launch {
            _isScanningLocal.value = true
            val count = repository.scanAndImportLocalMusic()
            _isScanningLocal.value = false
            _snackbarMessage.emit(
                if (count > 0) "Imported $count audio file(s) from device"
                else "No extra audio files found on device storage"
            )
        }
    }

    // Playlists
    fun observePlaylistSongs(playlistId: String): Flow<List<SongEntity>> =
        repository.observeSongsForPlaylist(playlistId)

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description)
            _snackbarMessage.emit("Playlist \"$name\" created")
        }
    }

    fun updatePlaylist(playlistId: String, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updatePlaylist(playlistId, name, description)
            _snackbarMessage.emit("Playlist updated")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _snackbarMessage.emit("Playlist deleted")
        }
    }

    fun addSongToPlaylist(playlistId: String, song: SongEntity, playlistName: String) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, song.id)
            _snackbarMessage.emit("Added to \"$playlistName\"")
        }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun moveSongInPlaylist(playlistId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.moveSongInPlaylist(playlistId, fromIndex, toIndex)
        }
    }

    // Lyrics
    fun fetchOnlineLyrics(song: SongEntity) {
        if (_isFetchingLyrics.value) return
        viewModelScope.launch {
            _isFetchingLyrics.value = true
            val result = repository.fetchOnlineLyrics(song)
            _isFetchingLyrics.value = false
            result.onSuccess {
                _snackbarMessage.emit("Synced lyrics loaded from LRCLib")
            }.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "Could not find lyrics online")
            }
        }
    }

    fun adjustLyricsOffset(song: SongEntity, deltaMs: Int) {
        viewModelScope.launch {
            repository.updateLyricsOffset(song.id, song.lyricsOffsetMs + deltaMs)
        }
    }

    fun saveCustomLyrics(songId: String, text: String) {
        viewModelScope.launch {
            repository.saveCustomLyrics(songId, text)
            _snackbarMessage.emit("Lyrics saved")
        }
    }

    fun clearLyricsCache() {
        viewModelScope.launch {
            repository.clearAllLyrics()
            _snackbarMessage.emit("Lyrics cache cleared")
        }
    }

    // Equalizer & Audio FX
    fun toggleEqEnabled(enabled: Boolean) {
        fxEngine.updateState(enabled = enabled)
        persistFx()
    }

    fun applyEqPreset(preset: EqPresetEntity) {
        val bands = preset.bandLevelsCsv.split(",").mapNotNull { it.toIntOrNull() }
            .takeIf { it.size == 5 } ?: listOf(0, 0, 0, 0, 0)
        fxEngine.updateState(
            enabled = true,
            presetId = preset.id,
            bandLevelsMb = bands,
            bassBoostStrength = preset.bassBoostStrength,
            loudnessGainMb = preset.loudnessGainMb,
            reverbPreset = preset.reverbPreset,
        )
        persistFx()
    }

    fun setEqBand(index: Int, levelMb: Int) {
        val next = fxEngine.state.value.bandLevelsMb.toMutableList()
        if (index !in next.indices) return
        next[index] = levelMb
        fxEngine.updateState(presetId = "custom", bandLevelsMb = next)
        persistFx()
    }

    fun setBassBoost(strength: Int) {
        fxEngine.updateState(presetId = "custom", bassBoostStrength = strength)
        persistFx()
    }

    fun setLoudnessGain(gainMb: Int) {
        fxEngine.updateState(presetId = "custom", loudnessGainMb = gainMb)
        persistFx()
    }

    fun setReverbPreset(preset: Int) {
        fxEngine.updateState(presetId = "custom", reverbPreset = preset)
        persistFx()
    }

    fun saveCustomEqPreset(name: String) {
        if (name.isBlank()) return
        val st = fxEngine.state.value
        viewModelScope.launch {
            val id = repository.saveCustomEqPreset(
                name = name,
                bands = st.bandLevelsMb,
                bassBoost = st.bassBoostStrength,
                loudnessGainMb = st.loudnessGainMb,
                reverbPreset = st.reverbPreset,
            )
            fxEngine.updateState(presetId = id)
            persistFx()
            _snackbarMessage.emit("Saved preset \"$name\"")
        }
    }

    fun deleteCustomEqPreset(id: String) {
        viewModelScope.launch {
            repository.deleteCustomEqPreset(id)
            _snackbarMessage.emit("Preset deleted")
        }
    }

    private fun persistFx() {
        val st = fxEngine.state.value
        viewModelScope.launch {
            repository.saveEqPrefs(
                enabled = st.enabled,
                presetId = st.activePresetId,
                bands = st.bandLevelsMb,
                bassBoost = st.bassBoostStrength,
                loudnessGainMb = st.loudnessGainMb,
                reverbPreset = st.reverbPreset,
            )
        }
    }

    // Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDynamicAccent(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicAccent(enabled) }
    }

    fun setLoudnessNormalize(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLoudnessNormalize(enabled)
            fxEngine.updateState(loudnessGainMb = if (enabled) 350 else 0)
            persistFx()
        }
    }

    fun setLyricsFontSize(sizeSp: Float) {
        viewModelScope.launch { repository.setLyricsFontSize(sizeSp) }
    }

    fun setAutoplayQueue(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoplayQueue(enabled) }
    }

    fun setShowAudioBadges(enabled: Boolean) {
        viewModelScope.launch { repository.setShowAudioBadges(enabled) }
    }
}
