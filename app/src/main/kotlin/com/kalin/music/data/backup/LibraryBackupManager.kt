package com.kalin.music.data.backup

import com.kalin.music.data.db.AppVisualStyle
import com.kalin.music.data.db.EqPresetEntity
import com.kalin.music.data.db.KalinDao
import com.kalin.music.data.db.LyricsEntity
import com.kalin.music.data.db.PlaylistEntity
import com.kalin.music.data.db.PlaylistSongCrossRef
import com.kalin.music.data.db.ScreenTransitionStyle
import com.kalin.music.data.db.SongEntity
import com.kalin.music.data.db.ThemeMode
import com.kalin.music.data.prefs.AppPreferences
import com.kalin.music.data.prefs.SongBookmark
import com.kalin.music.data.prefs.SongBookmarksStore
import com.kalin.music.data.prefs.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupSong(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: String,
    val artworkUri: String? = null,
    val genre: String = "Ambient",
    val formatLabel: String = "WAV",
    val sampleRateHz: Int = 44100,
    val bitrateKbps: Int = 1411,
    val year: Int = 2026,
    val liked: Boolean = false,
    val isBuiltInSample: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = 0L,
    val accentHex: Long = 0xFF8B5CF6L,
    val lyricsOffsetMs: Int = 0,
)

@Serializable
data class BackupPlaylist(
    val id: String,
    val name: String,
    val description: String = "",
    val artworkUri: String? = null,
    val accentHex: Long = 0xFF7C3AEDL,
    val createdAt: Long = 0L,
    val songIds: List<String> = emptyList(),
)

@Serializable
data class BackupLyrics(
    val songId: String,
    val syncedLrc: String,
    val source: String = "Built-in",
    val updatedAt: Long = 0L,
)

@Serializable
data class BackupEqPreset(
    val id: String,
    val name: String,
    val bandLevelsCsv: String,
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val reverbPreset: Int = 0,
)

@Serializable
data class BackupSettings(
    val themeMode: String = ThemeMode.OBSIDIAN.name,
    val dynamicAccent: Boolean = true,
    val ambientGlowStrength: Float = 0.72f,
    val textOutlineEnabled: Boolean = true,
    val showAudioBadges: Boolean = true,
    val transitionStyle: String = ScreenTransitionStyle.AUTO.name,
    val visualStyle: String = AppVisualStyle.MESH_GLASS_GRAIN.name,
    val skipSilence: Boolean = false,
    val crossfadeSeconds: Int = 2,
    val loudnessNormalize: Boolean = false,
    val defaultSpeed: Float = 1.0f,
    val autoplayQueue: Boolean = true,
    val autoPauseHeadset: Boolean = true,
    val keepScreenOn: Boolean = false,
    val vinylModeDefault: Boolean = false,
    val lyricsFontSizeSp: Float = 22f,
    val autoFetchLyrics: Boolean = true,
    val eqEnabled: Boolean = true,
    val activePresetId: String = "flat",
    val bassBoost: Int = 0,
    val loudnessGainMb: Int = 0,
    val reverbPreset: Int = 0,
    val bandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
)

@Serializable
data class KalinBackupBundle(
    val app: String = "Kalin Music 503",
    val formatVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val songs: List<BackupSong> = emptyList(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val lyrics: List<BackupLyrics> = emptyList(),
    val eqPresets: List<BackupEqPreset> = emptyList(),
    val bookmarks: List<SongBookmark> = emptyList(),
    val settings: BackupSettings = BackupSettings(),
)

data class BackupRestoreSummary(
    val songsRestored: Int,
    val playlistsRestored: Int,
    val lyricsRestored: Int,
    val eqPresetsRestored: Int,
    val bookmarksRestored: Int,
)

/**
 * Respaldo total sin cuenta ni permisos de almacenamiento (usa SAF CreateDocument/OpenDocument).
 * Exporta e importa biblioteca, playlists ordenadas, letras guardadas, EQ, marcadores y ajustes.
 */
object LibraryBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun buildBackupJson(
        dao: KalinDao,
        prefs: AppPreferences,
        bookmarksStore: SongBookmarksStore,
    ): String = withContext(Dispatchers.IO) {
        val songs = dao.observeAllSongs().first()
        val playlists = dao.observePlaylists().first()
        val backupPlaylists = playlists.map { pl ->
            val refs = dao.getPlaylistCrossRefs(pl.id)
            BackupPlaylist(
                id = pl.id,
                name = pl.name,
                description = pl.description,
                artworkUri = pl.artworkUri,
                accentHex = pl.accentHex,
                createdAt = pl.createdAt,
                songIds = refs.map { it.songId },
            )
        }
        val lyrics = songs.mapNotNull { song ->
            dao.getLyrics(song.id)?.let {
                BackupLyrics(it.songId, it.syncedLrc, it.source, it.updatedAt)
            }
        }
        val customPresets = dao.observeEqPresets().first()
            .filterNot { it.isBuiltIn }
            .map {
                BackupEqPreset(
                    id = it.id,
                    name = it.name,
                    bandLevelsCsv = it.bandLevelsCsv,
                    bassBoostStrength = it.bassBoostStrength,
                    loudnessGainMb = it.loudnessGainMb,
                    reverbPreset = it.reverbPreset,
                )
            }
        val settings = prefs.settings.first()
        val bundle = KalinBackupBundle(
            songs = songs.map { s ->
                BackupSong(
                    id = s.id,
                    title = s.title,
                    artist = s.artist,
                    album = s.album,
                    durationMs = s.durationMs,
                    uri = s.uri,
                    artworkUri = s.artworkUri,
                    genre = s.genre,
                    formatLabel = s.formatLabel,
                    sampleRateHz = s.sampleRateHz,
                    bitrateKbps = s.bitrateKbps,
                    year = s.year,
                    liked = s.liked,
                    isBuiltInSample = s.isBuiltInSample,
                    playCount = s.playCount,
                    lastPlayedAt = s.lastPlayedAt,
                    addedAt = s.addedAt,
                    accentHex = s.accentHex,
                    lyricsOffsetMs = s.lyricsOffsetMs,
                )
            },
            playlists = backupPlaylists,
            lyrics = lyrics,
            eqPresets = customPresets,
            bookmarks = bookmarksStore.exportAll(),
            settings = settings.toBackupSettings(),
        )
        json.encodeToString(bundle)
    }

    suspend fun restoreBackupJson(
        rawJson: String,
        dao: KalinDao,
        prefs: AppPreferences,
        bookmarksStore: SongBookmarksStore,
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val bundle = json.decodeFromString<KalinBackupBundle>(rawJson)
            val validSongIds = mutableSetOf<String>()
            var songsCount = 0
            bundle.songs.forEach { bs ->
                if (bs.id.isBlank()) return@forEach
                val existing = dao.getSongById(bs.id)
                val entity = if (existing != null) {
                    // Preserva URI válida local si ya existe en el dispositivo
                    existing.copy(
                        liked = bs.liked || existing.liked,
                        playCount = maxOf(existing.playCount, bs.playCount),
                        lastPlayedAt = maxOf(existing.lastPlayedAt, bs.lastPlayedAt),
                        lyricsOffsetMs = bs.lyricsOffsetMs,
                    )
                } else {
                    SongEntity(
                        id = bs.id,
                        title = bs.title,
                        artist = bs.artist,
                        album = bs.album,
                        durationMs = bs.durationMs,
                        uri = bs.uri,
                        artworkUri = bs.artworkUri,
                        genre = bs.genre,
                        formatLabel = bs.formatLabel,
                        sampleRateHz = bs.sampleRateHz,
                        bitrateKbps = bs.bitrateKbps,
                        year = bs.year,
                        liked = bs.liked,
                        isBuiltInSample = bs.isBuiltInSample,
                        playCount = bs.playCount,
                        lastPlayedAt = bs.lastPlayedAt,
                        addedAt = if (bs.addedAt > 0L) bs.addedAt else System.currentTimeMillis(),
                        accentHex = bs.accentHex,
                        lyricsOffsetMs = bs.lyricsOffsetMs,
                    )
                }
                dao.upsertSong(entity)
                validSongIds.add(entity.id)
                songsCount++
            }
            // Incluir canciones ya existentes para enlazar playlists correctamente
            dao.observeAllSongs().first().forEach { validSongIds.add(it.id) }

            var playlistsCount = 0
            bundle.playlists.forEach { bp ->
                if (bp.id.isBlank() || bp.name.isBlank()) return@forEach
                dao.upsertPlaylist(
                    PlaylistEntity(
                        id = bp.id,
                        name = bp.name,
                        description = bp.description,
                        artworkUri = bp.artworkUri,
                        accentHex = bp.accentHex,
                        createdAt = if (bp.createdAt > 0L) bp.createdAt else System.currentTimeMillis(),
                    )
                )
                val refs = bp.songIds
                    .filter { it in validSongIds }
                    .distinct()
                    .mapIndexed { idx, songId ->
                        PlaylistSongCrossRef(playlistId = bp.id, songId = songId, position = idx)
                    }
                dao.clearPlaylistSongs(bp.id)
                if (refs.isNotEmpty()) {
                    dao.insertPlaylistSongs(refs)
                }
                playlistsCount++
            }

            var lyricsCount = 0
            bundle.lyrics.forEach { bl ->
                if (bl.songId.isBlank() || bl.syncedLrc.isBlank()) return@forEach
                dao.upsertLyrics(
                    LyricsEntity(
                        songId = bl.songId,
                        syncedLrc = bl.syncedLrc,
                        source = bl.source,
                        updatedAt = if (bl.updatedAt > 0L) bl.updatedAt else System.currentTimeMillis(),
                    )
                )
                lyricsCount++
            }

            var eqCount = 0
            bundle.eqPresets.forEach { eq ->
                if (eq.id.isBlank() || eq.name.isBlank()) return@forEach
                dao.upsertEqPreset(
                    EqPresetEntity(
                        id = eq.id,
                        name = eq.name,
                        bandLevelsCsv = eq.bandLevelsCsv,
                        bassBoostStrength = eq.bassBoostStrength,
                        loudnessGainMb = eq.loudnessGainMb,
                        reverbPreset = eq.reverbPreset,
                        isBuiltIn = false,
                    )
                )
                eqCount++
            }

            val bookmarksCount = bookmarksStore.importMerge(bundle.bookmarks)
            prefs.applyBackupSettings(bundle.settings)

            BackupRestoreSummary(
                songsRestored = songsCount,
                playlistsRestored = playlistsCount,
                lyricsRestored = lyricsCount,
                eqPresetsRestored = eqCount,
                bookmarksRestored = bookmarksCount,
            )
        }
    }

    private fun UserSettings.toBackupSettings() = BackupSettings(
        themeMode = themeMode.name,
        dynamicAccent = dynamicAccent,
        ambientGlowStrength = ambientGlowStrength,
        textOutlineEnabled = textOutlineEnabled,
        showAudioBadges = showAudioBadges,
        transitionStyle = transitionStyle.name,
        visualStyle = visualStyle.name,
        skipSilence = skipSilence,
        crossfadeSeconds = crossfadeSeconds,
        loudnessNormalize = loudnessNormalize,
        defaultSpeed = defaultSpeed,
        autoplayQueue = autoplayQueue,
        autoPauseHeadset = autoPauseHeadset,
        keepScreenOn = keepScreenOn,
        vinylModeDefault = vinylModeDefault,
        lyricsFontSizeSp = lyricsFontSizeSp,
        autoFetchLyrics = autoFetchLyrics,
        eqEnabled = eqEnabled,
        activePresetId = activePresetId,
        bassBoost = bassBoost,
        loudnessGainMb = loudnessGainMb,
        reverbPreset = reverbPreset,
        bandLevels = bandLevels,
    )
}
