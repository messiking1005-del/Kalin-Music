package com.kalin.music.data

import android.content.Context
import com.kalin.music.data.audio.SampleAudioGenerator
import com.kalin.music.data.db.EqPresetEntity
import com.kalin.music.data.db.KalinDatabase
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.PlaylistEntity
import com.kalin.music.data.db.PlaylistSongCrossRef
import com.kalin.music.data.db.PlaylistWithSongs
import com.kalin.music.data.db.SearchHistoryEntity
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.data.lyrics.LrclibClient
import com.kalin.music.data.backup.BackupRestoreSummary
import com.kalin.music.data.backup.LibraryBackupManager
import com.kalin.music.data.prefs.AppPreferences
import com.kalin.music.data.prefs.SongBookmark
import com.kalin.music.data.prefs.SongBookmarksStore
import com.kalin.music.data.prefs.UserSettings
import com.kalin.music.data.scanner.LocalMusicScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

sealed class DownloadActionResult {
    data class DownloadedAudio(val fileSizeKb: Long) : DownloadActionResult()
    data class AlreadyDownloaded(val filePath: String) : DownloadActionResult()
    data class SavedMetadataOnly(val reason: String) : DownloadActionResult()
}

data class PlaylistDownloadSummary(
    val total: Int,
    val downloadedFiles: Int,
    val metadataAndLyricsSaved: Int,
    val alreadyAvailable: Int,
    val failed: Int,
)

class KalinRepository(private val context: Context) {

    private val dao = KalinDatabase.getInstance(context).kalinDao()
    private val prefs = AppPreferences(context)
    private val bookmarksStore = SongBookmarksStore(context)
    private val metaPrefs = context.getSharedPreferences("kalin_song_meta", Context.MODE_PRIVATE)
    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    val allSongs: Flow<List<SongEntity>> = dao.observeAllSongs()
    val likedSongs: Flow<List<SongEntity>> = dao.observeLikedSongs()
    val recentSongs: Flow<List<SongEntity>> = dao.observeRecentSongs()
    val topSongs: Flow<List<SongEntity>> = dao.observeTopSongs()
    val playlistsWithSongs: Flow<List<PlaylistWithSongs>> = dao.observePlaylistsWithSongs()
    val searchHistory: Flow<List<SearchHistoryEntity>> = dao.observeSearchHistory()
    val eqPresets: Flow<List<EqPresetEntity>> = dao.observeEqPresets()
    val lyricsCount: Flow<Int> = dao.observeLyricsCount()
    val userSettings: Flow<UserSettings> = prefs.settings
    val bookmarks = bookmarksStore.bookmarks

    suspend fun initializeLibraryIfNeeded() {
        val builtInPresets = listOf(
            EqPresetEntity("flat", "Plano", "0,0,0,0,0", 0, 0, 0, true),
            EqPresetEntity("bass", "Más bajos", "700,450,50,0,100", 650, 200, 0, true),
            EqPresetEntity("vocal", "Voces claras", "-200,50,450,600,250", 100, 150, 1, true),
            EqPresetEntity("warm_vinyl", "Vinilo cálido", "400,250,0,-150,-300", 300, 100, 2, true),
            EqPresetEntity("late_night", "Noche", "350,150,-100,200,300", 250, 400, 4, true),
            EqPresetEntity("electronic", "Electrónica", "550,250,-100,300,500", 500, 250, 3, true),
            EqPresetEntity("acoustic", "Acústico", "250,150,100,300,350", 120, 0, 1, true),
        )
        dao.insertEqPresetsIgnore(builtInPresets)

        val (sampleSongs, sampleLyrics) = SampleAudioGenerator.ensureSamples(context)
        dao.insertSongsIgnore(sampleSongs)
        for (lyric in sampleLyrics) {
            if (dao.getLyrics(lyric.songId) == null) {
                dao.upsertLyrics(lyric)
            }
        }

        // Seed two starter playlists on very first launch
        if (dao.getPlaylistCrossRefs("pl_late_night").isEmpty() && dao.getSongCount() > 0) {
            dao.upsertPlaylist(
                PlaylistEntity(
                    id = "pl_late_night",
                    name = "Noche Turquesa",
                    description = "Ritmos ambientales suaves y vibras lo-fi nocturnas.",
                    artworkUri = "android.resource://${context.packageName}/drawable/img_cover_midnight",
                    accentHex = 0xFF15D8D6L,
                )
            )
            val ids = listOf("sample_obsidian_drift", "sample_velvet_rain", "sample_lavender_echoes")
            ids.forEachIndexed { i, id ->
                dao.insertPlaylistSong(PlaylistSongCrossRef("pl_late_night", id, position = i))
            }
        }
        if (dao.getPlaylistCrossRefs("pl_prism_focus").isEmpty() && dao.getSongCount() > 0) {
            dao.upsertPlaylist(
                PlaylistEntity(
                    id = "pl_prism_focus",
                    name = "Enfoque Neón",
                    description = "Pulsos electrónicos nítidos y texturas brillantes.",
                    artworkUri = "android.resource://${context.packageName}/drawable/img_cover_prism",
                    accentHex = 0xFF7C3AEDL,
                )
            )
            val ids = listOf("sample_prism_horizon", "sample_neon_transit", "sample_slate_morning")
            ids.forEachIndexed { i, id ->
                dao.insertPlaylistSong(PlaylistSongCrossRef("pl_prism_focus", id, position = i))
            }
        }
    }

    suspend fun scanAndImportLocalMusic(): Int {
        val localSongs = LocalMusicScanner.scanDeviceAudio(context)
        if (localSongs.isNotEmpty()) {
            dao.insertSongsIgnore(localSongs)
        }
        return localSongs.size
    }

    suspend fun toggleLike(songId: String, currentlyLiked: Boolean) {
        dao.setSongLiked(songId, !currentlyLiked)
    }

    suspend fun recordSongPlay(songId: String) {
        dao.recordPlay(songId, System.currentTimeMillis())
    }

    suspend fun updateLyricsOffset(songId: String, offsetMs: Int) {
        dao.updateLyricsOffset(songId, offsetMs.coerceIn(-4000, 4000))
    }

    fun observeSongsForPlaylist(playlistId: String): Flow<List<SongEntity>> =
        dao.observeSongsForPlaylist(playlistId)

    suspend fun createPlaylist(name: String, description: String): String {
        val id = "pl_${UUID.randomUUID().toString().take(8)}"
        val covers = listOf("img_cover_midnight", "img_cover_velvet", "img_cover_prism")
        val accents = listOf(0xFF159DEEL, 0xFF0D62E4L, 0xFF3CC1E7L)
        val pick = kotlin.math.abs(name.hashCode()) % covers.size
        dao.upsertPlaylist(
            PlaylistEntity(
                id = id,
                name = name.trim(),
                description = description.trim(),
                artworkUri = "android.resource://${context.packageName}/drawable/${covers[pick]}",
                accentHex = accents[pick],
            )
        )
        return id
    }

    suspend fun updatePlaylist(playlistId: String, name: String, description: String) {
        dao.updatePlaylistMeta(playlistId, name.trim(), description.trim())
    }

    suspend fun deletePlaylist(playlistId: String) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: String, songId: String) {
        val nextPos = dao.nextPlaylistPosition(playlistId)
        dao.insertPlaylistSong(PlaylistSongCrossRef(playlistId, songId, position = nextPos))
    }

    suspend fun removeSongFromPlaylist(playlistId: String, songId: String) {
        dao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun moveSongInPlaylist(playlistId: String, fromIndex: Int, toIndex: Int) {
        val refs = dao.getPlaylistCrossRefs(playlistId).toMutableList()
        if (fromIndex !in refs.indices || toIndex !in refs.indices || fromIndex == toIndex) return
        val moved = refs.removeAt(fromIndex)
        refs.add(toIndex, moved)
        val updated = refs.mapIndexed { idx, ref -> ref.copy(position = idx) }
        dao.clearPlaylistSongs(playlistId)
        dao.insertPlaylistSongs(updated)
    }

    fun observeLyrics(songId: String): Flow<LyricsEntity?> = dao.observeLyrics(songId)

    suspend fun fetchOnlineLyrics(song: SongEntity): Result<LyricsEntity> {
        return LrclibClient.fetchLyrics(song.title, song.artist, song.durationMs).map { (text, source) ->
            val entity = LyricsEntity(songId = song.id, syncedLrc = text, source = source)
            dao.upsertLyrics(entity)
            entity
        }
    }

    suspend fun saveCustomLyrics(songId: String, text: String) {
        dao.upsertLyrics(LyricsEntity(songId = songId, syncedLrc = text, source = "Custom"))
    }

    suspend fun clearAllLyrics() = dao.clearAllLyrics()

    suspend fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isNotEmpty()) {
            dao.upsertSearchQuery(SearchHistoryEntity(clean, System.currentTimeMillis()))
        }
    }

    suspend fun deleteSearch(query: String) = dao.deleteSearchQuery(query)
    suspend fun clearSearchHistory() = dao.clearSearchHistory()

    suspend fun saveCustomEqPreset(
        name: String,
        bands: List<Int>,
        bassBoost: Int,
        loudnessGainMb: Int,
        reverbPreset: Int,
    ): String {
        val id = "eq_${UUID.randomUUID().toString().take(8)}"
        dao.upsertEqPreset(
            EqPresetEntity(
                id = id,
                name = name.trim(),
                bandLevelsCsv = bands.joinToString(","),
                bassBoostStrength = bassBoost,
                loudnessGainMb = loudnessGainMb,
                reverbPreset = reverbPreset,
                isBuiltIn = false,
            )
        )
        return id
    }

    suspend fun deleteCustomEqPreset(id: String) = dao.deleteCustomEqPreset(id)

    fun getSamplesDiskBytes(): Long = SampleAudioGenerator.getSamplesDiskBytes(context)
    suspend fun getLocalFileCount(): Int = dao.getLocalFileCount()

    // Online catalog (free, no login): YouTube Music InnerTube first, Audius API v1 fallback
    suspend fun fetchOnlineTrending(genre: String? = null): Result<List<SongEntity>> {
        val yt = com.kalin.music.data.online.YouTubeMusicClient.fetchTrending(genre)
        if (yt.isSuccess && !yt.getOrNull().isNullOrEmpty()) return yt
        val audius = com.kalin.music.data.online.AudiusClient.fetchTrending(genre)
        return if (audius.isSuccess && !audius.getOrNull().isNullOrEmpty()) audius else yt
    }

    suspend fun searchOnlineTracks(query: String): Result<List<SongEntity>> {
        val yt = com.kalin.music.data.online.YouTubeMusicClient.searchSongs(query)
        if (yt.isSuccess && !yt.getOrNull().isNullOrEmpty()) return yt
        val audius = com.kalin.music.data.online.AudiusClient.searchTracks(query)
        return if (audius.isSuccess && !audius.getOrNull().isNullOrEmpty()) audius else yt
    }

    suspend fun fetchRelatedSongs(
        song: SongEntity,
        excludeIds: Set<String> = emptySet(),
        limit: Int = 20,
    ): Result<List<SongEntity>> {
        val ytVideoId = com.kalin.music.data.online.YouTubeMusicClient.extractVideoId(song.uri)
        if (ytVideoId != null) {
            return com.kalin.music.data.online.YouTubeMusicClient.fetchRelatedRadioSongs(
                videoId = ytVideoId,
                artist = song.artist,
                title = song.title,
                excludeIds = excludeIds,
                limit = limit,
            )
        }
        return runCatching {
            val pool = allSongs.first().filter { it.id != song.id && it.id !in excludeIds }
            val sameArtist = pool.filter { it.artist.equals(song.artist, ignoreCase = true) }
            val genericGenres = setOf("youtube music", "unknown", "audio local", "")
            val seedGenre = song.genre.trim().lowercase()
            val sameGenre = if (seedGenre !in genericGenres) {
                pool.filter {
                    it.id !in sameArtist.map { s -> s.id }.toSet() &&
                        it.genre.trim().equals(seedGenre, ignoreCase = true)
                }
            } else {
                emptyList()
            }
            (sameArtist + sameGenre).take(limit)
        }
    }

    suspend fun fetchCreatorChannel(): Result<com.kalin.music.data.online.YouTubeChannelInfo> =
        com.kalin.music.data.online.YouTubeChannelClient.fetchChannel()

    suspend fun fetchArtistDiscography(artistName: String): Result<com.kalin.music.data.online.ArtistDiscography> {
        val local = runCatching { allSongs.first() }.getOrDefault(emptyList())
        return com.kalin.music.data.online.MusicCatalogClient.fetchArtistDiscography(artistName, local)
    }

    suspend fun fetchAlbumForSong(song: SongEntity): Result<com.kalin.music.data.online.AlbumDetail> {
        val local = runCatching { allSongs.first() }.getOrDefault(emptyList())
        return com.kalin.music.data.online.MusicCatalogClient.fetchAlbumForSong(song, local)
    }

    suspend fun fetchAlbumBySummary(
        summary: com.kalin.music.data.online.CatalogAlbumSummary,
    ): Result<com.kalin.music.data.online.AlbumDetail> {
        val local = runCatching { allSongs.first() }.getOrDefault(emptyList())
        return com.kalin.music.data.online.MusicCatalogClient.fetchAlbumBySummary(summary, local)
    }

    suspend fun importPlaylistFromUrl(
        rawUrl: String,
        onProgress: (String) -> Unit,
    ): Result<Pair<String, com.kalin.music.data.online.ImportedPlaylistResult>> {
        val importRes = com.kalin.music.data.online.PlaylistImporter.importFromUrl(rawUrl, onProgress)
        val imported = importRes.getOrElse { return Result.failure(it) }
        return withContext(Dispatchers.IO) {
            runCatching {
                val uniqueSongs = imported.songs.distinctBy { it.id }
                if (uniqueSongs.isEmpty()) {
                    error("No se encontraron canciones reproducibles en la playlist.")
                }
                val id = "pl_${UUID.randomUUID().toString().take(8)}"
                val accents = listOf(0xFF00C9C9L, 0xFFB000D8L, 0xFF159DEEL, 0xFF3CC1E7L)
                val pick = kotlin.math.abs(imported.title.hashCode()) % accents.size
                dao.upsertPlaylist(
                    PlaylistEntity(
                        id = id,
                        name = imported.title.trim().ifBlank { "Playlist importada" },
                        description = imported.description.trim(),
                        artworkUri = imported.artworkUrl
                            ?: "android.resource://${context.packageName}/drawable/img_cover_midnight",
                        accentHex = accents[pick],
                    )
                )
                dao.insertSongsIgnore(uniqueSongs)
                val refs = uniqueSongs.mapIndexed { idx, song ->
                    PlaylistSongCrossRef(playlistId = id, songId = song.id, position = idx)
                }
                dao.insertPlaylistSongs(refs)
                // Esperar a que Room publique la playlist para evitar race condition al abrirla
                withTimeoutOrNull(2500L) {
                    dao.observePlaylistsWithSongs().first { list -> list.any { it.playlist.id == id } }
                }
                id to imported.copy(songs = uniqueSongs)
            }
        }
    }

    fun getDislikedSongIds(): Set<String> =
        metaPrefs.getStringSet("disliked_ids", emptySet())?.toSet().orEmpty()

    fun setSongDisliked(songId: String, disliked: Boolean): Set<String> {
        val next = getDislikedSongIds().toMutableSet()
        if (disliked) next.add(songId) else next.remove(songId)
        metaPrefs.edit().putStringSet("disliked_ids", next).apply()
        return next
    }

    fun getDownloadedSongIds(): Set<String> {
        val fromDisk = downloadsDir.listFiles()
            ?.filter { it.isFile && it.length() > 0L }
            ?.map { it.nameWithoutExtension }
            ?.toSet()
            .orEmpty()
        val savedOffline = metaPrefs.getStringSet("offline_saved_ids", emptySet())?.toSet().orEmpty()
        return fromDisk + savedOffline
    }

    private fun downloadFileFor(songId: String): File {
        val safe = songId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(downloadsDir, "$safe.mp3")
    }

    suspend fun downloadTrackOrSaveOffline(
        song: SongEntity,
        onBytesDownloaded: ((bytesDelta: Long) -> Unit)? = null,
    ): Result<DownloadActionResult> = withContext(Dispatchers.IO) {
        runCatching {
            ensureSongSaved(song)
            val ytId = com.kalin.music.data.online.YouTubeMusicClient.extractVideoId(song.uri)
            if (ytId != null) {
                // YouTube no permite descargas directas de audio fuera de su app;
                // guardamos metadatos + letra sincronizada localmente y avisamos con honestidad.
                if (dao.getLyrics(song.id) == null) {
                    runCatching { fetchOnlineLyrics(song) }
                }
                val saved = metaPrefs.getStringSet("offline_saved_ids", emptySet())?.toMutableSet()
                    ?: mutableSetOf()
                saved.add(song.id)
                metaPrefs.edit().putStringSet("offline_saved_ids", saved).apply()
                return@runCatching DownloadActionResult.SavedMetadataOnly(
                    "YouTube no permite descargar el audio fuera de su app. Se guardó la ficha y la letra en tu biblioteca."
                )
            }

            if (song.isBuiltInSample || song.uri.startsWith("content://") || song.uri.startsWith("file://")) {
                return@runCatching DownloadActionResult.AlreadyDownloaded(song.uri)
            }

            if (!song.uri.startsWith("http://") && !song.uri.startsWith("https://")) {
                return@runCatching DownloadActionResult.SavedMetadataOnly(
                    "Esta fuente no admite descarga directa."
                )
            }

            val target = downloadFileFor(song.id)
            if (target.exists() && target.length() > 1024L) {
                return@runCatching DownloadActionResult.AlreadyDownloaded(target.absolutePath)
            }

            val partFile = File(downloadsDir, "${target.nameWithoutExtension}.part")
            downloadWithResumeAndRetry(
                initialUrl = song.uri,
                partFile = partFile,
                targetFile = target,
                onBytesDownloaded = onBytesDownloaded,
            )
            dao.upsertSong(song.copy(uri = target.toURI().toString()))
            DownloadActionResult.DownloadedAudio(target.length() / 1024L)
        }
    }

    private suspend fun downloadWithResumeAndRetry(
        initialUrl: String,
        partFile: File,
        targetFile: File,
        maxAttempts: Int = 3,
        onBytesDownloaded: ((bytesDelta: Long) -> Unit)? = null,
    ) {
        var lastError: Throwable? = null
        val bufferSize = 64 * 1024
        val buffer = ByteArray(bufferSize)

        for (attempt in 1..maxAttempts) {
            try {
                val existingBytes = if (partFile.exists()) partFile.length() else 0L
                val conn = openDownloadConnection(initialUrl, resumeFromBytes = existingBytes)
                try {
                    val code = conn.responseCode
                    val isResume = code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
                    if (code !in 200..299 && code != HttpURLConnection.HTTP_PARTIAL) {
                        if (code == 416 && existingBytes > 1024L) {
                            // El archivo parcial ya estaba completo
                            if (!partFile.renameTo(targetFile)) {
                                partFile.copyTo(targetFile, overwrite = true)
                                partFile.delete()
                            }
                            return
                        }
                        error("No se pudo descargar (HTTP $code)")
                    }
                    val expectedTotal = conn.contentLengthLong.let { len ->
                        when {
                            len <= 0L -> -1L
                            isResume -> existingBytes + len
                            else -> len
                        }
                    }

                    var written = if (isResume) existingBytes else 0L
                    BufferedInputStream(conn.inputStream, bufferSize).use { input ->
                        BufferedOutputStream(FileOutputStream(partFile, isResume), bufferSize).use { output ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                written += read
                                onBytesDownloaded?.invoke(read.toLong())
                            }
                            output.flush()
                        }
                    }

                    if (expectedTotal > 0L && written < expectedTotal) {
                        error("Descarga incompleta ($written / $expectedTotal bytes)")
                    }
                    if (written <= 1024L) {
                        partFile.delete()
                        error("Archivo de audio demasiado pequeño o inválido")
                    }
                    if (targetFile.exists()) targetFile.delete()
                    if (!partFile.renameTo(targetFile)) {
                        partFile.copyTo(targetFile, overwrite = true)
                        partFile.delete()
                    }
                    return
                } finally {
                    conn.disconnect()
                }
            } catch (err: Throwable) {
                lastError = err
                if (attempt < maxAttempts) {
                    delay(if (attempt == 1) 600L else 1400L)
                }
            }
        }
        throw lastError ?: IllegalStateException("No se pudo completar la descarga de audio.")
    }

    private fun openDownloadConnection(
        initialUrl: String,
        resumeFromBytes: Long,
        maxRedirects: Int = 5,
    ): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(maxRedirects + 1) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "KalinMusic503/1.1")
                setRequestProperty("Accept", "audio/*,*/*;q=0.8")
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Connection", "keep-alive")
                if (resumeFromBytes > 0L) {
                    setRequestProperty("Range", "bytes=$resumeFromBytes-")
                }
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) error("Redirección sin destino (HTTP $code)")
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        error("Demasiadas redirecciones al descargar el audio.")
    }

    suspend fun downloadPlaylistOffline(
        songs: List<SongEntity>,
        onProgress: (done: Int, total: Int, currentTitle: String) -> Unit,
    ): PlaylistDownloadSummary = coroutineScope {
        withContext(Dispatchers.IO) {
            val uniqueSongs = songs.distinctBy { it.id }
            val total = uniqueSongs.size
            val downloadedFiles = AtomicInteger(0)
            val metadataAndLyricsSaved = AtomicInteger(0)
            val alreadyAvailable = AtomicInteger(0)
            val failed = AtomicInteger(0)
            val completed = AtomicInteger(0)
            val totalBytes = AtomicLong(0L)
            val startedAtMs = System.currentTimeMillis()
            val alreadyOffline = getDownloadedSongIds()
            // Límite de 2 descargas simultáneas para velocidad estable sin saturar la red ni disparar HTTP 429
            val gate = Semaphore(2)

            uniqueSongs.map { song ->
                async {
                    gate.withPermit {
                        val ytId = com.kalin.music.data.online.YouTubeMusicClient.extractVideoId(song.uri)
                        if (song.id in alreadyOffline && ytId != null) {
                            alreadyAvailable.incrementAndGet()
                        } else {
                            val result = downloadTrackOrSaveOffline(song) { delta ->
                                totalBytes.addAndGet(delta)
                            }
                            result.onSuccess { outcome ->
                                when (outcome) {
                                    is DownloadActionResult.DownloadedAudio -> downloadedFiles.incrementAndGet()
                                    is DownloadActionResult.AlreadyDownloaded -> alreadyAvailable.incrementAndGet()
                                    is DownloadActionResult.SavedMetadataOnly -> metadataAndLyricsSaved.incrementAndGet()
                                }
                            }.onFailure {
                                failed.incrementAndGet()
                            }
                        }
                        val doneNow = completed.incrementAndGet()
                        val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000.0).coerceAtLeast(0.5)
                        val bytesNow = totalBytes.get()
                        val speedSuffix = if (bytesNow > 0L) {
                            val kbps = (bytesNow / 1024.0) / elapsedSec
                            if (kbps >= 1024.0) " • %.1f MB/s".format(kbps / 1024.0)
                            else " • %.0f KB/s".format(kbps)
                        } else ""
                        onProgress(doneNow, total, "${song.title}$speedSuffix")
                    }
                }
            }.awaitAll()

            onProgress(total, total, "")
            PlaylistDownloadSummary(
                total = total,
                downloadedFiles = downloadedFiles.get(),
                metadataAndLyricsSaved = metadataAndLyricsSaved.get(),
                alreadyAvailable = alreadyAvailable.get(),
                failed = failed.get(),
            )
        }
    }

    suspend fun removeSongFromCache(song: SongEntity): Int = withContext(Dispatchers.IO) {
        var clearedItems = 0
        val file = downloadFileFor(song.id)
        if (file.exists() && file.delete()) clearedItems++
        val saved = metaPrefs.getStringSet("offline_saved_ids", emptySet())?.toMutableSet()
            ?: mutableSetOf()
        if (saved.remove(song.id)) {
            metaPrefs.edit().putStringSet("offline_saved_ids", saved).apply()
            clearedItems++
        }
        val existingLyrics = dao.getLyrics(song.id)
        if (existingLyrics != null) {
            dao.deleteLyricsForSong(song.id)
            clearedItems++
        }
        setSongDisliked(song.id, false)
        clearedItems
    }

    suspend fun ensureSongSaved(song: SongEntity) {
        if (dao.getSongById(song.id) == null) {
            dao.upsertSong(song)
        }
    }

    suspend fun buildLibraryCsv(songs: List<SongEntity>): String {
        val sb = StringBuilder("Título,Artista,Álbum,Género,DuraciónSeg,Formato,Favorita\n")
        songs.forEach { s ->
            fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
            sb.append(
                "${esc(s.title)},${esc(s.artist)},${esc(s.album)},${esc(s.genre)},${s.durationMs / 1000L},${s.formatLabel},${if (s.liked) "Sí" else "No"}\n"
            )
        }
        return sb.toString()
    }

    // Preferences pass-through
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setDynamicAccent(enabled: Boolean) = prefs.setDynamicAccent(enabled)
    suspend fun setAmbientGlowStrength(value: Float) = prefs.setAmbientGlowStrength(value)
    suspend fun setTextOutlineEnabled(enabled: Boolean) = prefs.setTextOutlineEnabled(enabled)
    suspend fun setShowAudioBadges(enabled: Boolean) = prefs.setShowAudioBadges(enabled)
    suspend fun setTransitionStyle(style: com.kalin.music.data.db.ScreenTransitionStyle) = prefs.setTransitionStyle(style)
    suspend fun setVisualStyle(style: com.kalin.music.data.db.AppVisualStyle) = prefs.setVisualStyle(style)
    suspend fun setLiquidGlassEffectsEnabled(enabled: Boolean) = prefs.setLiquidGlassEffectsEnabled(enabled)
    suspend fun setSkipSilence(enabled: Boolean) = prefs.setSkipSilence(enabled)
    suspend fun setCrossfadeSeconds(seconds: Int) = prefs.setCrossfadeSeconds(seconds)
    suspend fun setLoudnessNormalize(enabled: Boolean) = prefs.setLoudnessNormalize(enabled)
    suspend fun setDefaultSpeed(speed: Float) = prefs.setDefaultSpeed(speed)
    suspend fun setAutoplayQueue(enabled: Boolean) = prefs.setAutoplayQueue(enabled)
    suspend fun setAutoPauseHeadset(enabled: Boolean) = prefs.setAutoPauseHeadset(enabled)
    suspend fun setKeepScreenOn(enabled: Boolean) = prefs.setKeepScreenOn(enabled)

    fun addBookmark(songId: String, positionMs: Long, label: String): SongBookmark =
        bookmarksStore.add(songId, positionMs, label)

    fun removeBookmark(bookmarkId: String) = bookmarksStore.remove(bookmarkId)

    suspend fun exportBackupJson(): String =
        LibraryBackupManager.buildBackupJson(dao, prefs, bookmarksStore)

    suspend fun importBackupJson(rawJson: String): Result<BackupRestoreSummary> =
        LibraryBackupManager.restoreBackupJson(rawJson, dao, prefs, bookmarksStore)
    suspend fun setVinylModeDefault(enabled: Boolean) = prefs.setVinylModeDefault(enabled)
    suspend fun setLyricsFontSize(sizeSp: Float) = prefs.setLyricsFontSize(sizeSp)
    suspend fun setAutoFetchLyrics(enabled: Boolean) = prefs.setAutoFetchLyrics(enabled)
    suspend fun saveEqPrefs(
        enabled: Boolean,
        presetId: String,
        bands: List<Int>,
        bassBoost: Int,
        loudnessGainMb: Int,
        reverbPreset: Int,
    ) = prefs.setEqState(enabled, presetId, bands, bassBoost, loudnessGainMb, reverbPreset)
}
