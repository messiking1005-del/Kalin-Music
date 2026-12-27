package com.kalin.music.data.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.kalin.music.data.db.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scans real audio files stored on the user's device via Android MediaStore.
 */
object LocalMusicScanner {

    private val accentPalette = listOf(
        0xFF15D8D6L,
        0xFF1198A6L,
        0xFF22D3EEL,
        0xFF0E6C7AL,
        0xFFA855F7L,
        0xFF2DD4BFL,
        0xFF0891B2L,
    )

    suspend fun scanDeviceAudio(context: Context): List<SongEntity> = withContext(Dispatchers.IO) {
        val result = mutableListOf<SongEntity>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.SIZE,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        val albumArtBase = Uri.parse("content://media/external/audio/albumart")

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Pista sin título"
                    val artistRaw = cursor.getString(artistCol)
                    val artist = if (artistRaw.isNullOrBlank() || artistRaw == "<unknown>") "Artista desconocido" else artistRaw
                    val albumRaw = cursor.getString(albumCol)
                    val album = if (albumRaw.isNullOrBlank() || albumRaw == "<unknown>") "Biblioteca local" else albumRaw
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durCol).coerceAtLeast(0L)
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val year = cursor.getInt(yearCol).takeIf { it in 1900..2100 } ?: 2026
                    val sizeBytes = cursor.getLong(sizeCol)
                    val kbps = if (durationMs > 0L) ((sizeBytes * 8L) / durationMs).toInt().coerceIn(64, 9216) else 320

                    val contentUri = ContentUris.withAppendedId(collection, mediaId).toString()
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBase, albumId).toString()
                    } else null

                    val format = when {
                        mime.contains("flac", ignoreCase = true) -> "FLAC"
                        mime.contains("wav", ignoreCase = true) -> "WAV"
                        mime.contains("opus", ignoreCase = true) || mime.contains("ogg", ignoreCase = true) -> "OPUS"
                        mime.contains("mp4", ignoreCase = true) || mime.contains("aac", ignoreCase = true) -> "M4A"
                        else -> "MP3"
                    }

                    result.add(
                        SongEntity(
                            id = "local_$mediaId",
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = durationMs,
                            uri = contentUri,
                            artworkUri = artUri,
                            genre = "Local",
                            formatLabel = format,
                            sampleRateHz = if (format == "FLAC") 48000 else 44100,
                            bitrateKbps = kbps,
                            year = year,
                            isBuiltInSample = false,
                            accentHex = accentPalette[(mediaId % accentPalette.size).toInt().coerceAtLeast(0)],
                        )
                    )
                }
            }
        }
        result
    }
}
