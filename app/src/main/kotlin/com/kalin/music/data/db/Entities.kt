package com.kalin.music.data.db

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Immutable
@Entity(
    tableName = "songs",
    indices = [Index("album"), Index("artist"), Index("liked")]
)
data class SongEntity(
    @PrimaryKey val id: String,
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
    val addedAt: Long = System.currentTimeMillis(),
    val accentHex: Long = 0xFF8B5CF6L,
    val lyricsOffsetMs: Int = 0,
)

@Immutable
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val artworkUri: String? = null,
    val accentHex: Long = 0xFF7C3AEDL,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("songId")]
)
data class PlaylistSongCrossRef(
    val playlistId: String,
    val songId: String,
    val position: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)

data class PlaylistWithSongs(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistSongCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "songId"
        )
    )
    val songs: List<SongEntity>,
)

@Immutable
@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey val songId: String,
    val syncedLrc: String,
    val source: String = "Built-in",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Immutable
@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis(),
)

@Immutable
@Entity(tableName = "eq_presets")
data class EqPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bandLevelsCsv: String, // 5 bands in millibels, e.g. "0,0,0,0,0"
    val bassBoostStrength: Int = 0, // 0..1000
    val loudnessGainMb: Int = 0, // 0..1500
    val reverbPreset: Int = 0, // 0=None, 1=SmallRoom, 2=MediumRoom, 3=LargeRoom, 4=MediumHall, 5=Plate
    val isBuiltIn: Boolean = false,
)

enum class LibraryFilter(val label: String) {
    SONGS("Canciones"),
    PLAYLISTS("Playlists"),
    ALBUMS("Álbumes"),
    ARTISTS("Artistas"),
    LIKED("Favoritas"),
}

enum class SortOption(val label: String) {
    TITLE("Título"),
    ARTIST("Artista"),
    RECENT("Recientes"),
    PLAYS("Más reproducidas"),
    DURATION("Duración"),
}

enum class RepeatModeState {
    OFF, ALL, ONE
}

enum class ThemeMode(val label: String) {
    OBSIDIAN("Aqua Nova"),
    PURE_BLACK("Midnight"),
    NEBULA_PULSE("Nebula Pulse"),
    CRIMSON_SLATE("Crimson Slate"),
    SYSTEM("Sistema"),
}

enum class ScreenTransitionStyle(val label: String) {
    AUTO("Mixto"),
    CAROUSEL("Carrusel"),
    ZIPPER("Zipper"),
    ZOOM_OUT("Zoom out"),
}

enum class AppVisualStyle(val label: String) {
    LIQUID_CLASSIC("Clásico"),
    MESH_GLASS_GRAIN("Mesh Grain"),
}
