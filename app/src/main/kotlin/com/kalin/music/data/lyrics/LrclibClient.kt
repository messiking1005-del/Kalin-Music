package com.kalin.music.data.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import kotlin.math.abs

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

@Serializable
private data class LrclibRecord(
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("duration") val duration: Double? = null,
    @SerialName("syncedLyrics") val syncedLyrics: String? = null,
    @SerialName("plainLyrics") val plainLyrics: String? = null,
)

@Serializable
private data class LyricsOvhResponse(
    @SerialName("lyrics") val lyrics: String? = null,
)

/**
 * Multi-strategy lyrics fetcher for LRCLib (https://lrclib.net) with Lyrics.ovh fallback.
 * Cleans typical YouTube / YouTube Music noise ("Video Oficial", "Letra", "feat.",
 * "Artist - Title", "- Topic", "VEVO", etc.) and scores candidates for accuracy.
 */
object LrclibClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val lrcRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)""")

    private val noiseBracketsRegex = Regex(
        """[\[(][^\]\)]*(official|oficial|video|audio|lyric|lyrics|letra|hd|4k|hq|visualizer|clip|en vivo|live|remaster|version|versión|prod\.|feat\.|ft\.|con |remix|topic|vevo|music video|m/v|mv)[^\]\)]*[\])]""",
        RegexOption.IGNORE_CASE,
    )
    private val anyBracketsRegex = Regex("""\s*[\[(][^\]\)]*[\])]\s*""")
    private val trailingNoiseRegex = Regex(
        """\s*[-|•·/]\s*(official|oficial|video oficial|audio oficial|lyric video|lyrics|letra|en vivo|live|visualizer|full audio|hd|4k).*$""",
        RegexOption.IGNORE_CASE,
    )
    private val featRegex = Regex("""\s+(feat\.?|ft\.?|featuring|con|x|with)\s+.+$""", RegexOption.IGNORE_CASE)
    private val artistJunkRegex = Regex("""\s*-\s*topic$|\s*vevo$|\s*official$|\s*oficial$|\s*music$|\s*música$""", RegexOption.IGNORE_CASE)
    private val genericArtistSet = setOf(
        "artista de youtube",
        "youtube music",
        "unknown",
        "desconocido",
        "various artists",
        "varios artistas",
        "distrito music 37",
    )

    suspend fun fetchLyrics(
        title: String,
        artist: String,
        durationMs: Long = 0L,
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val (parsedTitle, parsedArtist) = parseTitleAndArtist(title, artist)
            val durationSec = if (durationMs > 5_000L) (durationMs / 1000.0) else 0.0

            val candidateTitles = linkedSetOf(
                parsedTitle,
                stripFeat(parsedTitle),
                parsedTitle.replace(anyBracketsRegex, " ").trim(),
                stripFeat(parsedTitle.replace(anyBracketsRegex, " ").trim()),
            ).filter { it.length >= 2 }

            val cleanArtist = parsedArtist.takeIf { isUsefulArtist(it) }.orEmpty()
            val primaryArtist = cleanArtist
                .split(",", "&", "/", "•", "·", " x ", " X ", " feat", " ft", " con ")
                .firstOrNull()
                ?.trim()
                .orEmpty()
                .takeIf { isUsefulArtist(it) }
                .orEmpty()

            val collected = mutableListOf<LrclibRecord>()

            // 1) Búsqueda exacta rápida /api/get
            if (primaryArtist.isNotEmpty()) {
                for (t in candidateTitles.take(2)) {
                    val rec = fetchLrclibGet(t, primaryArtist, durationSec)
                    if (rec != null && (!rec.syncedLyrics.isNullOrBlank() || !rec.plainLyrics.isNullOrBlank())) {
                        val content = rec.syncedLyrics?.takeIf { it.isNotBlank() } ?: rec.plainLyrics.orEmpty()
                        return@runCatching content to "LRCLib"
                    }
                }
            }

            // 2) /api/search por track_name + artist_name
            if (primaryArtist.isNotEmpty()) {
                for (t in candidateTitles.take(2)) {
                    collected.addAll(fetchLrclibSearch("track_name=${enc(t)}&artist_name=${enc(primaryArtist)}"))
                }
            }

            // 3) /api/search?q="titulo artista" (muy efectivo para acentos y orden invertido)
            if (collected.none { !it.syncedLyrics.isNullOrBlank() } && primaryArtist.isNotEmpty()) {
                val mainTitle = candidateTitles.firstOrNull().orEmpty()
                if (mainTitle.isNotEmpty()) {
                    collected.addAll(fetchLrclibSearch("q=${enc("$mainTitle $primaryArtist")}"))
                }
            }

            // 4) /api/search solo por track_name (cuando el canal de YouTube no es el artista real)
            if (collected.none { !it.syncedLyrics.isNullOrBlank() }) {
                for (t in candidateTitles.take(2)) {
                    collected.addAll(fetchLrclibSearch("track_name=${enc(t)}"))
                }
            }

            // 5) /api/search?q="titulo" amplio
            if (collected.isEmpty()) {
                for (t in candidateTitles.take(2)) {
                    collected.addAll(fetchLrclibSearch("q=${enc(t)}"))
                }
            }

            val best = pickBestRecord(collected, candidateTitles.firstOrNull().orEmpty(), primaryArtist, durationSec)
            if (best != null) {
                val content = best.syncedLyrics?.takeIf { it.isNotBlank() } ?: best.plainLyrics.orEmpty()
                return@runCatching content to "LRCLib"
            }

            // 6) Respaldo final de texto plano vía api.lyrics.ovh
            if (primaryArtist.isNotEmpty()) {
                for (t in candidateTitles.take(2)) {
                    val plain = fetchLyricsOvh(primaryArtist, t)
                    if (!plain.isNullOrBlank()) {
                        return@runCatching plain to "Lyrics.ovh"
                    }
                }
            }

            error("No se encontraron letras para \"${parsedTitle.ifBlank { title }}\"")
        }
    }

    private fun parseTitleAndArtist(rawTitle: String, rawArtist: String): Pair<String, String> {
        var title = rawTitle.trim()
        var artist = rawArtist.trim().replace(artistJunkRegex, "").trim()

        // Primero limpia etiquetas típicas entre paréntesis/corchetes y sufijos de YouTube
        title = title
            .replace(noiseBracketsRegex, " ")
            .replace(trailingNoiseRegex, "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // Si el título trae formato "Artista - Canción", lo separamos automáticamente
        val dashParts = title.split(Regex("""\s+[-–—]\s+"""), limit = 2)
        if (dashParts.size == 2) {
            val left = dashParts[0].trim()
            val right = dashParts[1].trim()
            if (left.length in 2..45 && right.length >= 2) {
                val leftNorm = normalizeForCompare(left)
                val artistNorm = normalizeForCompare(artist)
                if (!isUsefulArtist(artist) || artistNorm.contains(leftNorm) || leftNorm.contains(artistNorm) || right.length >= left.length) {
                    if (!isUsefulArtist(artist)) {
                        artist = left.replace(artistJunkRegex, "").trim()
                    } else if (leftNorm != artistNorm && artistNorm.contains("youtube")) {
                        artist = left.replace(artistJunkRegex, "").trim()
                    }
                    title = right
                }
            }
        }

        // Quitar ruido restante como "|" o comillas decorativas
        title = title
            .substringBefore(" | ")
            .trim(' ', '-', '–', '—', '"', '\'', '“', '”', '|')

        artist = artist
            .replace(featRegex, "")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', '–', '—', '|')

        return title to artist
    }

    private fun stripFeat(text: String): String =
        text.replace(featRegex, "").replace(Regex("""\s+"""), " ").trim()

    private fun isUsefulArtist(artist: String): Boolean {
        val clean = artist.trim().lowercase()
        return clean.length >= 2 && clean !in genericArtistSet && !clean.contains("youtube")
    }

    private fun enc(value: String): String = URLEncoder.encode(value.trim(), "UTF-8")

    private fun httpGet(urlStr: String): String? {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "KalinMusic503/1.2 (https://github.com/realidkroo/mochy-music)")
        }
        return try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchLrclibGet(title: String, artist: String, durationSec: Double): LrclibRecord? {
        val base = "https://lrclib.net/api/get?track_name=${enc(title)}&artist_name=${enc(artist)}"
        val url = if (durationSec > 10.0) "$base&duration=${durationSec.toInt()}" else base
        val body = httpGet(url) ?: return null
        return runCatching { json.decodeFromString<LrclibRecord>(body) }.getOrNull()
    }

    private fun fetchLrclibSearch(queryString: String): List<LrclibRecord> {
        val body = httpGet("https://lrclib.net/api/search?$queryString") ?: return emptyList()
        return runCatching { json.decodeFromString<List<LrclibRecord>>(body) }.getOrDefault(emptyList())
    }

    private fun fetchLyricsOvh(artist: String, title: String): String? {
        val encArtist = enc(artist).replace("+", "%20")
        val encTitle = enc(title).replace("+", "%20")
        val body = httpGet("https://api.lyrics.ovh/v1/$encArtist/$encTitle") ?: return null
        return runCatching { json.decodeFromString<LyricsOvhResponse>(body).lyrics?.trim() }
            .getOrNull()
            ?.takeIf { it.length >= 20 }
    }

    private fun pickBestRecord(
        records: List<LrclibRecord>,
        targetTitle: String,
        targetArtist: String,
        durationSec: Double,
    ): LrclibRecord? {
        val withLyrics = records.filter {
            !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank()
        }
        if (withLyrics.isEmpty()) return null

        val titleNorm = normalizeForCompare(targetTitle)
        val artistNorm = normalizeForCompare(targetArtist)
        val titleWords = titleNorm.split(" ").filter { it.length >= 2 }.toSet()

        return withLyrics.maxByOrNull { rec ->
            var score = 0
            if (!rec.syncedLyrics.isNullOrBlank()) score += 40

            val recTitle = normalizeForCompare(rec.trackName.orEmpty())
            val recArtist = normalizeForCompare(rec.artistName.orEmpty())

            if (titleNorm.isNotEmpty() && recTitle == titleNorm) score += 35
            else if (titleNorm.isNotEmpty() && (recTitle.contains(titleNorm) || titleNorm.contains(recTitle))) score += 18
            else if (titleWords.isNotEmpty()) {
                val recWords = recTitle.split(" ").toSet()
                val overlap = titleWords.intersect(recWords).size
                score += overlap * 8
            }

            if (artistNorm.isNotEmpty()) {
                if (recArtist == artistNorm) score += 30
                else if (recArtist.contains(artistNorm) || artistNorm.contains(recArtist)) score += 18
            }

            val recDur = rec.duration
            if (durationSec > 10.0 && recDur != null && recDur > 10.0) {
                val diff = abs(recDur - durationSec)
                when {
                    diff <= 3.0 -> score += 20
                    diff <= 10.0 -> score += 10
                    diff > 45.0 -> score -= 20
                }
            }
            score
        }
    }

    private fun normalizeForCompare(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""[^a-z0-9]+"""), " ")
            .trim()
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
