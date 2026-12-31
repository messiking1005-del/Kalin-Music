package com.kalin.music.data.online

import com.kalin.music.data.db.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Serializable
private data class AudiusResponse(
    @SerialName("data") val data: List<AudiusTrack> = emptyList(),
)

@Serializable
private data class AudiusTrack(
    @SerialName("id") val id: String = "",
    @SerialName("title") val title: String = "Sin título",
    @SerialName("duration") val duration: Int = 0,
    @SerialName("genre") val genre: String? = null,
    @SerialName("play_count") val playCount: Long = 0L,
    @SerialName("is_streamable") val isStreamable: Boolean = true,
    @SerialName("user") val user: AudiusUser? = null,
    @SerialName("artwork") val artwork: AudiusArtwork? = null,
)

@Serializable
private data class AudiusUser(
    @SerialName("name") val name: String = "Artista desconocido",
    @SerialName("handle") val handle: String = "",
)

@Serializable
private data class AudiusArtwork(
    @SerialName("150x150") val small: String? = null,
    @SerialName("480x480") val medium: String? = null,
    @SerialName("1000x1000") val large: String? = null,
)

/**
 * Free, no-login, open catalog client powered by Audius API v1.
 * Provides real full-length streamable MP3 tracks, artwork, trending charts, and live search.
 */
object AudiusClient {

    private const val APP_NAME = "KalinMusic503"
    private val hosts = listOf(
        "https://api.audius.co",
        "https://discoveryprovider.audius.co",
    )
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val bluePalette = listOf(
        0xFF159DEEL,
        0xFF0D62E4L,
        0xFF3CC1E7L,
        0xFF1759A2L,
        0xFF3854B8L,
        0xFF04249BL,
    )

    suspend fun fetchTrending(genre: String? = null, limit: Int = 18): Result<List<SongEntity>> =
        withContext(Dispatchers.IO) {
            val genreParam = genre?.takeIf { it.isNotBlank() && it != "All" }?.let {
                "&genre=${URLEncoder.encode(it, "UTF-8")}"
            }.orEmpty()
            requestTracks("/v1/tracks/trending?time=week&limit=$limit$genreParam&app_name=$APP_NAME")
        }

    suspend fun searchTracks(query: String, limit: Int = 25): Result<List<SongEntity>> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext Result.success(emptyList())
            val encoded = URLEncoder.encode(q, "UTF-8")
            requestTracks("/v1/tracks/search?query=$encoded&limit=$limit&app_name=$APP_NAME")
        }

    private fun requestTracks(pathAndQuery: String): Result<List<SongEntity>> {
        var lastError: Throwable? = null
        for (host in hosts) {
            val result = runCatching {
                val url = URL("$host$pathAndQuery")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 9000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Connection", "keep-alive")
                    setRequestProperty("User-Agent", "$APP_NAME/1.1")
                }
                try {
                    if (conn.responseCode !in 200..299) {
                        error("HTTP ${conn.responseCode}")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val parsed = json.decodeFromString<AudiusResponse>(body)
                    parsed.data
                        .filter { it.id.isNotBlank() && it.isStreamable && it.duration > 0 }
                        .map { track ->
                            val art = track.artwork?.large ?: track.artwork?.medium ?: track.artwork?.small
                            val accent = bluePalette[kotlin.math.abs(track.id.hashCode()) % bluePalette.size]
                            SongEntity(
                                id = "audius_${track.id}",
                                title = track.title.ifBlank { "Sin título" },
                                artist = track.user?.name?.takeIf { it.isNotBlank() } ?: "Artista de Audius",
                                album = track.genre?.takeIf { it.isNotBlank() } ?: "Stream en línea",
                                durationMs = track.duration * 1000L,
                                uri = "$host/v1/tracks/${track.id}/stream?app_name=$APP_NAME",
                                artworkUri = art,
                                genre = track.genre?.takeIf { it.isNotBlank() } ?: "Electrónica",
                                formatLabel = "STREAM",
                                sampleRateHz = 44100,
                                bitrateKbps = 320,
                                isBuiltInSample = false,
                                playCount = track.playCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                                accentHex = accent,
                            )
                        }
                } finally {
                    conn.disconnect()
                }
            }
            if (result.isSuccess) return result
            lastError = result.exceptionOrNull()
        }
        return Result.failure(lastError ?: IllegalStateException("No se pudo conectar con el catálogo de música en línea."))
    }
}
