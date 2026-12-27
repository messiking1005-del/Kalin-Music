package com.kalin.music.data.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

@Serializable
private data class LrclibRecord(
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("syncedLyrics") val syncedLyrics: String? = null,
    @SerialName("plainLyrics") val plainLyrics: String? = null,
)

/**
 * Queries the free, public LRCLib lyrics database (https://lrclib.net) over HTTPS.
 */
object LrclibClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val lrcRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)""")

    suspend fun fetchLyrics(title: String, artist: String): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encTitle = URLEncoder.encode(title.trim(), "UTF-8")
                val encArtist = URLEncoder.encode(artist.trim(), "UTF-8")
                val url = URL("https://lrclib.net/api/search?track_name=$encTitle&artist_name=$encArtist")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "KalinMusic/1.0 (https://github.com/realidkroo/mochy-music)")
                }
                try {
                    if (conn.responseCode !in 200..299) {
                        error("La búsqueda de letras devolvió HTTP ${conn.responseCode}")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val records = json.decodeFromString<List<LrclibRecord>>(body)
                    val match = records.firstOrNull { !it.syncedLyrics.isNullOrBlank() }
                        ?: records.firstOrNull { !it.plainLyrics.isNullOrBlank() }
                        ?: error("No se encontraron letras en LRCLib")

                    val content = match.syncedLyrics?.takeIf { it.isNotBlank() }
                        ?: match.plainLyrics.orEmpty()
                    content to "LRCLib"
                } finally {
                    conn.disconnect()
                }
            }
        }

    fun parseLrc(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val parsed = mutableListOf<LyricLine>()
        val rawLines = raw.lines()
        var foundTimestamps = false
        for (line in rawLines) {
            val match = lrcRegex.matchEntire(line.trim())
            if (match != null) {
                foundTimestamps = true
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isNotEmpty()) {
                    parsed.add(LyricLine(minutes * 60_000L + seconds * 1000L + millis, text))
                }
            }
        }
        return if (foundTimestamps) {
            parsed.sortedBy { it.timestampMs }
        } else {
            // Plain text lyrics fallback spread evenly for display
            rawLines.map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { idx, line ->
                LyricLine(idx * 4000L, line)
            }
        }
    }
}
