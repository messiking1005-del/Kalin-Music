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
import com.kalin.music.data.DownloadActionResult
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.data.online.AlbumDetail
import com.kalin.music.data.online.ArtistDiscography
import com.kalin.music.data.online.CatalogAlbumSummary
import com.kalin.music.data.online.YouTubeChannelInfo
import com.kalin.music.data.online.YouTubeMusicClient
import com.kalin.music.data.prefs.SongBookmark
import com.kalin.music.data.prefs.UserSettings
import com.kalin.music.playback.AudioFxState
import com.kalin.music.playback.PlaybackUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

    val bookmarks: StateFlow<List<SongBookmark>> = repository.bookmarks

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state
    val fxState: StateFlow<AudioFxState> = fxEngine.state

    private val _selectedHomeMood = MutableStateFlow("Todo")
    val selectedHomeMood: StateFlow<String> = _selectedHomeMood.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchOnlineMode = MutableStateFlow(true)
    val searchOnlineMode: StateFlow<Boolean> = _searchOnlineMode.asStateFlow()

    private val _onlineTrending = MutableStateFlow<List<SongEntity>>(emptyList())
    val onlineTrending: StateFlow<List<SongEntity>> = _onlineTrending.asStateFlow()

    private val _onlineSearchResults = MutableStateFlow<List<SongEntity>>(emptyList())
    val onlineSearchResults: StateFlow<List<SongEntity>> = _onlineSearchResults.asStateFlow()

    private val _isLoadingTrending = MutableStateFlow(false)
    val isLoadingTrending: StateFlow<Boolean> = _isLoadingTrending.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    private val _onlineError = MutableStateFlow<String?>(null)
    val onlineError: StateFlow<String?> = _onlineError.asStateFlow()

    private val _onlineSearchError = MutableStateFlow<String?>(null)
    val onlineSearchError: StateFlow<String?> = _onlineSearchError.asStateFlow()

    private val _creatorChannel = MutableStateFlow(YouTubeChannelInfo())
    val creatorChannel: StateFlow<YouTubeChannelInfo> = _creatorChannel.asStateFlow()

    private val _isLoadingCreatorChannel = MutableStateFlow(false)
    val isLoadingCreatorChannel: StateFlow<Boolean> = _isLoadingCreatorChannel.asStateFlow()

    private val _creatorChannelError = MutableStateFlow<String?>(null)
    val creatorChannelError: StateFlow<String?> = _creatorChannelError.asStateFlow()

    private val _artistDiscography = MutableStateFlow<ArtistDiscography?>(null)
    val artistDiscography: StateFlow<ArtistDiscography?> = _artistDiscography.asStateFlow()

    private val _isLoadingArtist = MutableStateFlow(false)
    val isLoadingArtist: StateFlow<Boolean> = _isLoadingArtist.asStateFlow()

    private val _artistError = MutableStateFlow<String?>(null)
    val artistError: StateFlow<String?> = _artistError.asStateFlow()

    private val _albumDetail = MutableStateFlow<AlbumDetail?>(null)
    val albumDetail: StateFlow<AlbumDetail?> = _albumDetail.asStateFlow()

    private val _isLoadingAlbum = MutableStateFlow(false)
    val isLoadingAlbum: StateFlow<Boolean> = _isLoadingAlbum.asStateFlow()

    private val _albumError = MutableStateFlow<String?>(null)
    val albumError: StateFlow<String?> = _albumError.asStateFlow()

    private var artistJob: Job? = null
    private var albumJob: Job? = null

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

    private val _isImportingPlaylist = MutableStateFlow(false)
    val isImportingPlaylist: StateFlow<Boolean> = _isImportingPlaylist.asStateFlow()

    private val _importPlaylistStatus = MutableStateFlow<String?>(null)
    val importPlaylistStatus: StateFlow<String?> = _importPlaylistStatus.asStateFlow()

    private val _importPlaylistError = MutableStateFlow<String?>(null)
    val importPlaylistError: StateFlow<String?> = _importPlaylistError.asStateFlow()

    private val _dislikedSongIds = MutableStateFlow<Set<String>>(emptySet())
    val dislikedSongIds: StateFlow<Set<String>> = _dislikedSongIds.asStateFlow()

    private val _downloadedSongIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadedSongIds: StateFlow<Set<String>> = _downloadedSongIds.asStateFlow()

    private val _downloadingPlaylistId = MutableStateFlow<String?>(null)
    val downloadingPlaylistId: StateFlow<String?> = _downloadingPlaylistId.asStateFlow()

    private val _playlistDownloadProgress = MutableStateFlow(0f)
    val playlistDownloadProgress: StateFlow<Float> = _playlistDownloadProgress.asStateFlow()

    private val _playlistDownloadStatus = MutableStateFlow<String?>(null)
    val playlistDownloadStatus: StateFlow<String?> = _playlistDownloadStatus.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val autoFetchedLyricsIds = mutableSetOf<String>()
    private var onlineSearchJob: Job? = null

    // Same-genre radio session anchored to the song the user searched/selected
    private var radioSeedSong: SongEntity? = null
    private var radioActive = false
    private var radioExhausted = false
    private var radioExtendAttemptedForQueueSize = -1
    private var radioJob: Job? = null
    private var radioExtendJob: Job? = null
    private val radioSeenIds = mutableSetOf<String>()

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
            _dislikedSongIds.value = repository.getDislikedSongIds()
            _downloadedSongIds.value = repository.getDownloadedSongIds()
            val saved = repository.userSettings.first()
            fxEngine.updateState(
                enabled = saved.eqEnabled,
                presetId = saved.activePresetId,
                bandLevelsMb = saved.bandLevels,
                bassBoostStrength = saved.bassBoost,
                loudnessGainMb = saved.loudnessGainMb,
                reverbPreset = saved.reverbPreset,
            )
            playbackController.setSkipSilence(saved.skipSilence)
            playbackController.setCrossfadeSeconds(saved.crossfadeSeconds)
            playbackController.setAutoplayQueue(saved.autoplayQueue)
            playbackController.setPlaybackSpeed(saved.defaultSpeed)

            // Fetch real online trending tracks (YouTube Music InnerTube, Audius fallback) + creator YouTube channel
            refreshOnlineTrending()
            refreshCreatorChannel()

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

            // Auto-fetch synced lyrics when track changes if enabled + extend active genre radio
            launch {
                var lastId: String? = null
                playbackState.collect { st ->
                    val song = st.currentSong
                    if (song != null && song.id != lastId) {
                        lastId = song.id
                        if (userSettings.value.autoFetchLyrics && !song.isBuiltInSample) {
                            autoFetchLyricsQuietly(song)
                        }
                    }
                    maybeExtendRadioQueue(st)
                }
            }
        }
    }

    fun refreshOnlineTrending(genre: String? = null) {
        if (_isLoadingTrending.value) return
        viewModelScope.launch {
            _isLoadingTrending.value = true
            _onlineError.value = null
            val res = repository.fetchOnlineTrending(genre)
            _isLoadingTrending.value = false
            res.onSuccess { tracks ->
                val savedMap = allSongs.value.associateBy { it.id }
                _onlineTrending.value = tracks.map { savedMap[it.id] ?: it }
                if (tracks.isEmpty()) {
                    _onlineError.value = "No hay tendencias disponibles en este momento."
                }
            }.onFailure { err ->
                _onlineError.value = err.message ?: "No se pudo conectar con YouTube Music."
            }
        }
    }

    fun refreshCreatorChannel() {
        if (_isLoadingCreatorChannel.value) return
        viewModelScope.launch {
            _isLoadingCreatorChannel.value = true
            _creatorChannelError.value = null
            val res = repository.fetchCreatorChannel()
            _isLoadingCreatorChannel.value = false
            res.onSuccess { info ->
                val savedMap = allSongs.value.associateBy { it.id }
                val syncedVideos = info.videos.map { savedMap[it.id] ?: it }
                _creatorChannel.value = info.copy(videos = syncedVideos)
                if (syncedVideos.isEmpty()) {
                    _creatorChannelError.value = "Aún no se pudieron obtener las pistas del canal."
                }
            }.onFailure { err ->
                _creatorChannelError.value = err.message ?: "No se pudo cargar el canal."
            }
        }
    }

    fun loadArtistDiscography(artistName: String) {
        val clean = artistName.trim()
        if (clean.isEmpty()) return
        artistJob?.cancel()
        _artistDiscography.value = null
        _artistError.value = null
        _isLoadingArtist.value = true
        artistJob = viewModelScope.launch {
            val res = repository.fetchArtistDiscography(clean)
            _isLoadingArtist.value = false
            res.onSuccess { disc ->
                val savedMap = allSongs.value.associateBy { it.id }
                val syncedTop = disc.topSongs.map { savedMap[it.id] ?: it }
                _artistDiscography.value = disc.copy(topSongs = syncedTop)
            }.onFailure { err ->
                _artistError.value = err.message ?: "No se pudo cargar la discografía de $clean."
            }
        }
    }

    fun loadAlbumForSong(song: SongEntity) {
        albumJob?.cancel()
        _albumDetail.value = null
        _albumError.value = null
        _isLoadingAlbum.value = true
        albumJob = viewModelScope.launch {
            val res = repository.fetchAlbumForSong(song)
            _isLoadingAlbum.value = false
            res.onSuccess { detail ->
                val savedMap = allSongs.value.associateBy { it.id }
                val synced = detail.tracks.map { savedMap[it.id] ?: it }
                _albumDetail.value = detail.copy(tracks = synced)
            }.onFailure { err ->
                _albumError.value = err.message ?: "No se pudo cargar el álbum."
            }
        }
    }

    fun loadAlbumBySummary(summary: CatalogAlbumSummary) {
        albumJob?.cancel()
        _albumDetail.value = null
        _albumError.value = null
        _isLoadingAlbum.value = true
        albumJob = viewModelScope.launch {
            val res = repository.fetchAlbumBySummary(summary)
            _isLoadingAlbum.value = false
            res.onSuccess { detail ->
                val savedMap = allSongs.value.associateBy { it.id }
                val synced = detail.tracks.map { savedMap[it.id] ?: it }
                _albumDetail.value = detail.copy(tracks = synced)
            }.onFailure { err ->
                _albumError.value = err.message ?: "No se pudo cargar el álbum."
            }
        }
    }

    fun setSearchOnlineMode(online: Boolean) {
        _searchOnlineMode.value = online
    }

    fun searchOnline(query: String) {
        val clean = query.trim()
        _searchQuery.value = query
        onlineSearchJob?.cancel()
        if (clean.isEmpty()) {
            _onlineSearchResults.value = emptyList()
            _onlineSearchError.value = null
            _isSearchingOnline.value = false
            return
        }
        onlineSearchJob = viewModelScope.launch {
            repository.recordSearch(clean)
            _isSearchingOnline.value = true
            _onlineSearchError.value = null
            val res = repository.searchOnlineTracks(clean)
            _isSearchingOnline.value = false
            res.onSuccess { tracks ->
                val savedMap = allSongs.value.associateBy { it.id }
                _onlineSearchResults.value = tracks.map { savedMap[it.id] ?: it }
            }.onFailure { err ->
                _onlineSearchError.value = err.message ?: "Error al buscar en YouTube Music. Revisa tu conexión."
            }
        }
    }

    fun setHomeMood(mood: String) {
        _selectedHomeMood.value = mood
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        onlineSearchJob?.cancel()
        val clean = query.trim()
        if (clean.isEmpty()) {
            _onlineSearchResults.value = emptyList()
            _onlineSearchError.value = null
            _isSearchingOnline.value = false
            return
        }
        if (_searchOnlineMode.value && clean.length >= 2) {
            onlineSearchJob = viewModelScope.launch {
                delay(450L)
                _isSearchingOnline.value = true
                _onlineSearchError.value = null
                val res = repository.searchOnlineTracks(clean)
                _isSearchingOnline.value = false
                res.onSuccess { tracks ->
                    val savedMap = allSongs.value.associateBy { it.id }
                    _onlineSearchResults.value = tracks.map { savedMap[it.id] ?: it }
                }.onFailure { err ->
                    _onlineSearchError.value = err.message ?: "Error al buscar en YouTube Music. Revisa tu conexión."
                }
            }
        }
    }

    fun submitSearch(query: String) {
        _searchQuery.value = query
        if (query.isNotBlank()) {
            if (_searchOnlineMode.value) {
                searchOnline(query)
            } else {
                viewModelScope.launch { repository.recordSearch(query) }
            }
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch { repository.deleteSearch(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            _snackbarMessage.emit("Historial de búsqueda borrado")
        }
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun playSong(song: SongEntity, queue: List<SongEntity> = allSongs.value) {
        viewModelScope.launch {
            // Ensure online streamed tracks exist in Room before updating play count / likes / lyrics
            repository.ensureSongSaved(song)
        }
        val isYt = YouTubeMusicClient.extractVideoId(song.uri) != null
        val isSameQueueTap = (queue === playbackState.value.queue)
        val shouldStartRadio = !isSameQueueTap && (
            queue === _onlineSearchResults.value ||
                queue === _onlineTrending.value ||
                (queue === recentSongs.value && isYt) ||
                (queue === allSongs.value && isYt) ||
                (queue.size <= 1 && isYt)
            )

        if (shouldStartRadio) {
            startGenreRadioSession(song)
            return
        }

        if (!isSameQueueTap) {
            // Explicit playlist, album, liked list, or local library list — do not hijack queue
            stopGenreRadioSession()
        }
        playbackController.playSong(song, queue)
    }

    private fun startGenreRadioSession(seed: SongEntity) {
        radioJob?.cancel()
        radioExtendJob?.cancel()
        radioSeedSong = seed
        radioActive = true
        radioExhausted = false
        radioExtendAttemptedForQueueSize = -1
        radioSeenIds.clear()
        radioSeenIds.add(seed.id)

        // Start playback immediately with the selected song while suggestions load
        playbackController.playSong(seed, listOf(seed))

        radioJob = viewModelScope.launch {
            val result = repository.fetchRelatedSongs(
                song = seed,
                excludeIds = radioSeenIds.toSet() + _dislikedSongIds.value,
                limit = 20,
            )
            if (!radioActive || radioSeedSong?.id != seed.id) return@launch
            result.onSuccess { tracks ->
                if (tracks.isEmpty()) {
                    radioExhausted = true
                    return@onSuccess
                }
                val savedMap = allSongs.value.associateBy { it.id }
                val merged = tracks.map { t ->
                    savedMap[t.id]?.copy(genre = t.genre) ?: t
                }
                radioSeenIds.addAll(merged.map { it.id })
                radioExtendAttemptedForQueueSize = -1
                playbackController.replaceUpcomingWithSuggestions(seed.id, merged)
                val cleanArtist = seed.artist.trim()
                val label = if (cleanArtist.isNotEmpty() && !cleanArtist.equals("Artista de YouTube", ignoreCase = true)) {
                    "Siguientes canciones similares a $cleanArtist"
                } else {
                    "Siguientes sugerencias del mismo estilo"
                }
                _snackbarMessage.tryEmit(label)
            }.onFailure {
                radioExhausted = true
            }
        }
    }

    private fun maybeExtendRadioQueue(st: PlaybackUiState) {
        val seed = radioSeedSong ?: return
        if (!radioActive || radioExhausted || radioExtendJob?.isActive == true || radioJob?.isActive == true) return
        if (st.queue.size <= 1) return
        val nearEndThreshold = (st.queue.lastIndex - 2).coerceAtLeast(0)
        if (st.currentIndex < nearEndThreshold) return
        if (st.queue.size == radioExtendAttemptedForQueueSize) return

        radioExtendAttemptedForQueueSize = st.queue.size
        val exclude = radioSeenIds.toSet() + _dislikedSongIds.value + st.queue.map { it.id }
        radioExtendJob = viewModelScope.launch {
            val result = repository.fetchRelatedSongs(
                song = seed,
                excludeIds = exclude,
                limit = 15,
            )
            if (!radioActive || radioSeedSong?.id != seed.id) return@launch
            result.onSuccess { tracks ->
                if (tracks.isEmpty()) {
                    radioExhausted = true
                    return@onSuccess
                }
                val savedMap = allSongs.value.associateBy { it.id }
                val merged = tracks.map { t ->
                    savedMap[t.id]?.copy(genre = t.genre) ?: t
                }
                radioSeenIds.addAll(merged.map { it.id })
                playbackController.appendSuggestions(merged)
            }.onFailure {
                radioExhausted = true
            }
        }
    }

    private fun stopGenreRadioSession() {
        radioJob?.cancel()
        radioExtendJob?.cancel()
        radioJob = null
        radioExtendJob = null
        radioActive = false
        radioExhausted = false
        radioExtendAttemptedForQueueSize = -1
        radioSeedSong = null
        radioSeenIds.clear()
    }

    fun playAll(songs: List<SongEntity>, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val list = if (shuffle) songs.shuffled() else songs
        playSong(list.first(), list)
    }

    fun playNextInQueue(song: SongEntity) {
        viewModelScope.launch {
            repository.ensureSongSaved(song)
        }
        playbackController.playNextInQueue(song)
        _snackbarMessage.tryEmit("\"${song.title}\" agregada como siguiente")
    }

    fun addToEndOfQueue(song: SongEntity) {
        viewModelScope.launch {
            repository.ensureSongSaved(song)
        }
        playbackController.addToEndOfQueue(song)
        _snackbarMessage.tryEmit("\"${song.title}\" agregada al final de la cola")
    }

    fun startRadioForSong(song: SongEntity) {
        viewModelScope.launch {
            repository.ensureSongSaved(song)
        }
        startGenreRadioSession(song)
    }

    fun dislikeSong(song: SongEntity) {
        viewModelScope.launch {
            val updated = repository.setSongDisliked(song.id, true)
            _dislikedSongIds.value = updated
            if (song.liked) {
                repository.ensureSongSaved(song)
                repository.toggleLike(song.id, currentlyLiked = true)
            }
            if (playbackState.value.currentSong?.id == song.id && playbackState.value.queue.size > 1) {
                playbackController.skipNext()
            }
            _snackbarMessage.emit("No volveremos a sugerir \"${song.title}\"")
        }
    }

    fun revertToOriginal(song: SongEntity) {
        playbackController.setPlaybackSpeed(1.0f)
        playbackController.setPlaybackPitch(1.0f)
        _snackbarMessage.tryEmit("Audio restaurado a velocidad y tono originales (1.0x)")
    }

    fun downloadSong(song: SongEntity) {
        viewModelScope.launch {
            val res = repository.downloadTrackOrSaveOffline(song)
            _downloadedSongIds.value = repository.getDownloadedSongIds()
            res.onSuccess { outcome ->
                when (outcome) {
                    is DownloadActionResult.DownloadedAudio ->
                        _snackbarMessage.emit("Descargada para escuchar sin conexión (${outcome.fileSizeKb} KB)")
                    is DownloadActionResult.AlreadyDownloaded ->
                        _snackbarMessage.emit("Esta canción ya está disponible sin conexión.")
                    is DownloadActionResult.SavedMetadataOnly ->
                        _snackbarMessage.emit(outcome.reason)
                }
            }.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "No se pudo descargar esta canción.")
            }
        }
    }

    fun removeFromCache(song: SongEntity) {
        viewModelScope.launch {
            val count = repository.removeSongFromCache(song)
            _downloadedSongIds.value = repository.getDownloadedSongIds()
            _dislikedSongIds.value = repository.getDislikedSongIds()
            autoFetchedLyricsIds.remove(song.id)
            _snackbarMessage.emit(
                if (count > 0) "Se quitó \"${song.title}\" de la caché."
                else "\"${song.title}\" no tenía archivos guardados en caché."
            )
        }
    }

    fun setLyricsOffsetExact(song: SongEntity, offsetMs: Int) {
        viewModelScope.launch {
            repository.ensureSongSaved(song)
            repository.updateLyricsOffset(song.id, offsetMs.coerceIn(-4000, 4000))
        }
    }

    fun clearImportPlaylistError() {
        _importPlaylistError.value = null
    }

    fun downloadPlaylist(playlistId: String, songs: List<SongEntity>, playlistName: String) {
        if (songs.isEmpty()) {
            _snackbarMessage.tryEmit("Esta playlist no tiene canciones para descargar.")
            return
        }
        if (_downloadingPlaylistId.value != null) {
            _snackbarMessage.tryEmit("Ya hay una descarga de playlist en curso.")
            return
        }
        viewModelScope.launch {
            _downloadingPlaylistId.value = playlistId
            _playlistDownloadProgress.value = 0f
            _playlistDownloadStatus.value = "Preparando ${songs.size} canciones..."
            val summary = repository.downloadPlaylistOffline(songs) { done, total, currentTitle ->
                _playlistDownloadProgress.value = if (total > 0) done.toFloat() / total.toFloat() else 0f
                _playlistDownloadStatus.value = if (done < total && currentTitle.isNotBlank()) {
                    "Guardando ($done/$total): $currentTitle"
                } else {
                    "Finalizando..."
                }
            }
            _downloadedSongIds.value = repository.getDownloadedSongIds()
            _downloadingPlaylistId.value = null
            _playlistDownloadProgress.value = 0f
            _playlistDownloadStatus.value = null

            val parts = buildList {
                if (summary.downloadedFiles > 0) add("${summary.downloadedFiles} audio(s) descargado(s)")
                if (summary.metadataAndLyricsSaved > 0) add("${summary.metadataAndLyricsSaved} ficha(s) + letras de YouTube")
                if (summary.alreadyAvailable > 0) add("${summary.alreadyAvailable} ya guardada(s)")
                if (summary.failed > 0) add("${summary.failed} con error")
            }
            val ytNote = if (summary.metadataAndLyricsSaved > 0) {
                " (YouTube no permite extraer MP3 fuera de su app)"
            } else ""
            _snackbarMessage.emit(
                "\"$playlistName\": ${parts.joinToString(" • ").ifBlank { "sin cambios" }}$ytNote"
            )
        }
    }

    fun importPlaylistFromUrl(
        url: String,
        downloadAll: Boolean = false,
        onImported: (String) -> Unit,
    ) {
        if (_isImportingPlaylist.value) return
        viewModelScope.launch {
            _isImportingPlaylist.value = true
            _importPlaylistError.value = null
            _importPlaylistStatus.value = "Conectando con el enlace..."
            val res = repository.importPlaylistFromUrl(url) { status ->
                _importPlaylistStatus.value = status
            }
            _isImportingPlaylist.value = false
            res.onSuccess { (playlistId, imported) ->
                _importPlaylistStatus.value = null
                val note = if (imported.unmatchedCount > 0) {
                    " (${imported.unmatchedCount} sin coincidencia)"
                } else ""
                _snackbarMessage.emit(
                    "Playlist \"${imported.title}\" importada con ${imported.songs.size} canciones$note"
                )
                onImported(playlistId)
                if (downloadAll) {
                    downloadPlaylist(playlistId, imported.songs, imported.title)
                }
            }.onFailure { err ->
                _importPlaylistStatus.value = null
                _importPlaylistError.value = err.message ?: "No se pudo importar la playlist."
            }
        }
    }

    fun buildDiagnosticLog(): String {
        val st = playbackState.value
        val song = st.currentSong
        return buildString {
            appendLine("=== Kalin Music 503 — Registro de reproducción ===")
            appendLine("Canción: ${song?.title ?: "Ninguna"}")
            appendLine("Artista: ${song?.artist ?: "-"}")
            appendLine("Álbum: ${song?.album ?: "-"}")
            appendLine("ID: ${song?.id ?: "-"}")
            appendLine("URI: ${song?.uri ?: "-"}")
            appendLine("Estado: isPlaying=${st.isPlaying}, buffering=${st.isResolvingStream}")
            appendLine("Posición: ${st.positionMs} ms / ${st.durationMs} ms")
            appendLine("Velocidad/Tono: ${st.speed}x / ${st.pitch}x")
            appendLine("Cola: ${st.queue.size} canciones (índice ${st.currentIndex})")
            appendLine("Radio por género: activa=$radioActive, semilla=${radioSeedSong?.title ?: "-"}")
            appendLine("Último error: ${st.errorMessage ?: "Ninguno"}")
            appendLine("Transición: ${userSettings.value.transitionStyle.name}, Tema: ${userSettings.value.themeMode.name}")
        }
    }

    fun toggleLike(song: SongEntity) {
        viewModelScope.launch {
            repository.ensureSongSaved(song)
            val newLiked = !song.liked
            repository.toggleLike(song.id, song.liked)
            // Keep online lists immediately reactive to heart toggles
            _onlineTrending.value = _onlineTrending.value.map {
                if (it.id == song.id) it.copy(liked = newLiked) else it
            }
            _onlineSearchResults.value = _onlineSearchResults.value.map {
                if (it.id == song.id) it.copy(liked = newLiked) else it
            }
        }
    }

    fun scanDeviceMusic() {
        if (_isScanningLocal.value) return
        viewModelScope.launch {
            _isScanningLocal.value = true
            val count = repository.scanAndImportLocalMusic()
            _isScanningLocal.value = false
            _snackbarMessage.emit(
                if (count > 0) "Se importaron $count archivo(s) de audio"
                else "No se encontraron más archivos de audio en el dispositivo"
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
            _snackbarMessage.emit("Playlist \"$name\" creada")
        }
    }

    fun updatePlaylist(playlistId: String, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updatePlaylist(playlistId, name, description)
            _snackbarMessage.emit("Playlist actualizada")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _snackbarMessage.emit("Playlist eliminada")
        }
    }

    fun addSongToPlaylist(playlistId: String, song: SongEntity, playlistName: String) {
        viewModelScope.launch {
            // Required to satisfy Room ForeignKey(playlist_songs.songId -> songs.id) for online streams
            repository.ensureSongSaved(song)
            repository.addSongToPlaylist(playlistId, song.id)
            _snackbarMessage.emit("Agregada a \"$playlistName\"")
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
    private fun autoFetchLyricsQuietly(song: SongEntity) {
        if (!autoFetchedLyricsIds.add(song.id)) return
        viewModelScope.launch {
            val existing = repository.observeLyrics(song.id).first()
            if (existing == null) {
                repository.ensureSongSaved(song)
                repository.fetchOnlineLyrics(song)
            }
        }
    }

    fun fetchOnlineLyrics(song: SongEntity) {
        if (_isFetchingLyrics.value) return
        viewModelScope.launch {
            _isFetchingLyrics.value = true
            repository.ensureSongSaved(song)
            val result = repository.fetchOnlineLyrics(song)
            _isFetchingLyrics.value = false
            result.onSuccess { lyrics ->
                val label = if (lyrics.source == "Lyrics.ovh") {
                    "Letras cargadas desde Lyrics.ovh"
                } else {
                    "Letras sincronizadas cargadas desde LRCLib"
                }
                _snackbarMessage.emit(label)
            }.onFailure { err ->
                _snackbarMessage.emit(err.message ?: "No se encontraron letras en línea")
            }
        }
    }

    fun adjustLyricsOffset(song: SongEntity, deltaMs: Int) {
        viewModelScope.launch {
            repository.ensureSongSaved(song)
            repository.updateLyricsOffset(song.id, song.lyricsOffsetMs + deltaMs)
        }
    }

    fun saveCustomLyrics(songId: String, text: String) {
        viewModelScope.launch {
            repository.saveCustomLyrics(songId, text)
            _snackbarMessage.emit("Letras guardadas")
        }
    }

    fun clearLyricsCache() {
        viewModelScope.launch {
            autoFetchedLyricsIds.clear()
            repository.clearAllLyrics()
            _snackbarMessage.emit("Caché de letras borrada")
        }
    }

    fun exportLibraryCsv(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val csv = repository.buildLibraryCsv(allSongs.value)
            onReady(csv)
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
            _snackbarMessage.emit("Preajuste \"$name\" guardado")
        }
    }

    fun deleteCustomEqPreset(id: String) {
        viewModelScope.launch {
            repository.deleteCustomEqPreset(id)
            _snackbarMessage.emit("Preajuste eliminado")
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

    fun setAmbientGlowStrength(value: Float) {
        viewModelScope.launch { repository.setAmbientGlowStrength(value) }
    }

    fun setTextOutlineEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setTextOutlineEnabled(enabled) }
    }

    fun setShowAudioBadges(enabled: Boolean) {
        viewModelScope.launch { repository.setShowAudioBadges(enabled) }
    }

    fun setTransitionStyle(style: com.kalin.music.data.db.ScreenTransitionStyle) {
        viewModelScope.launch { repository.setTransitionStyle(style) }
    }

    fun setVisualStyle(style: com.kalin.music.data.db.AppVisualStyle) {
        viewModelScope.launch { repository.setVisualStyle(style) }
    }

    fun setLiquidGlassEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setLiquidGlassEffectsEnabled(enabled) }
    }

    fun toggleVisualStyle() {
        val next = if (userSettings.value.visualStyle == com.kalin.music.data.db.AppVisualStyle.MESH_GLASS_GRAIN) {
            com.kalin.music.data.db.AppVisualStyle.LIQUID_CLASSIC
        } else {
            com.kalin.music.data.db.AppVisualStyle.MESH_GLASS_GRAIN
        }
        viewModelScope.launch {
            repository.setVisualStyle(next)
            _snackbarMessage.emit(
                if (next == com.kalin.music.data.db.AppVisualStyle.MESH_GLASS_GRAIN) {
                    "Estilo Mesh Glass + Grain activado"
                } else {
                    "Volviste al estilo Clásico"
                }
            )
        }
    }

    fun setSkipSilence(enabled: Boolean) {
        playbackController.setSkipSilence(enabled)
        viewModelScope.launch { repository.setSkipSilence(enabled) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        playbackController.setCrossfadeSeconds(seconds)
        viewModelScope.launch { repository.setCrossfadeSeconds(seconds) }
    }

    fun setLoudnessNormalize(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLoudnessNormalize(enabled)
            fxEngine.updateState(loudnessGainMb = if (enabled) 350 else 0)
            persistFx()
        }
    }

    fun setDefaultSpeed(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
        viewModelScope.launch { repository.setDefaultSpeed(speed) }
    }

    fun setAutoplayQueue(enabled: Boolean) {
        playbackController.setAutoplayQueue(enabled)
        viewModelScope.launch { repository.setAutoplayQueue(enabled) }
    }

    fun setAutoPauseHeadset(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoPauseHeadset(enabled) }
    }

    fun addSongBookmark(song: SongEntity, positionMs: Long, label: String) {
        viewModelScope.launch {
            repository.ensureSongSaved(song)
            repository.addBookmark(song.id, positionMs, label)
            _snackbarMessage.emit("Marcador guardado en ${formatMsSimple(positionMs)}")
        }
    }

    fun removeSongBookmark(bookmarkId: String) {
        repository.removeBookmark(bookmarkId)
        _snackbarMessage.tryEmit("Marcador eliminado")
    }

    fun filterOutRemixesAndLive() {
        val pattern = Regex(
            """\b(remix|live|en vivo|concierto|session|sesión|acústico|acoustic|mashup|slowed|reverb|sped up|nightcore|version|versión)\b""",
            RegexOption.IGNORE_CASE,
        )
        val removed = playbackController.filterUpcomingQueue { song ->
            !pattern.containsMatchIn(song.title)
        }
        _snackbarMessage.tryEmit(
            if (removed > 0) "Se quitaron $removed remix / en vivo de la cola"
            else "No había remixes ni versiones en vivo en la cola"
        )
    }

    fun filterOutCurrentArtist() {
        val seenArtists = mutableSetOf<String>()
        playbackState.value.currentSong?.artist?.trim()?.lowercase()?.let {
            if (it.isNotEmpty()) seenArtists.add(it)
        }
        val removed = playbackController.filterUpcomingQueue { song ->
            val key = song.artist.trim().lowercase()
            if (key.isEmpty()) true else seenArtists.add(key)
        }
        _snackbarMessage.tryEmit(
            if (removed > 0) "Se quitaron $removed pistas con artista repetido"
            else "Todos los artistas en cola ya son distintos"
        )
    }

    fun exportFullBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.exportBackupJson() }
                .onSuccess(onReady)
                .onFailure { err ->
                    _snackbarMessage.emit(err.message ?: "No se pudo crear el respaldo")
                }
        }
    }

    fun importFullBackup(rawJson: String) {
        viewModelScope.launch {
            val res = repository.importBackupJson(rawJson)
            res.onSuccess { summary ->
                val saved = repository.userSettings.first()
                fxEngine.updateState(
                    enabled = saved.eqEnabled,
                    presetId = saved.activePresetId,
                    bandLevelsMb = saved.bandLevels,
                    bassBoostStrength = saved.bassBoost,
                    loudnessGainMb = saved.loudnessGainMb,
                    reverbPreset = saved.reverbPreset,
                )
                playbackController.setSkipSilence(saved.skipSilence)
                playbackController.setCrossfadeSeconds(saved.crossfadeSeconds)
                playbackController.setAutoplayQueue(saved.autoplayQueue)
                playbackController.setPlaybackSpeed(saved.defaultSpeed)
                _snackbarMessage.emit(
                    "Respaldo restaurado: ${summary.songsRestored} pistas, ${summary.playlistsRestored} playlists y ${summary.bookmarksRestored} marcadores"
                )
            }.onFailure { err ->
                _snackbarMessage.emit("Respaldo inválido: ${err.message ?: "formato no compatible"}")
            }
        }
    }

    private fun formatMsSimple(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { repository.setKeepScreenOn(enabled) }
    }

    fun setVinylModeDefault(enabled: Boolean) {
        viewModelScope.launch { repository.setVinylModeDefault(enabled) }
    }

    fun setLyricsFontSize(sizeSp: Float) {
        viewModelScope.launch { repository.setLyricsFontSize(sizeSp) }
    }

    fun setAutoFetchLyrics(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoFetchLyrics(enabled) }
    }
}
