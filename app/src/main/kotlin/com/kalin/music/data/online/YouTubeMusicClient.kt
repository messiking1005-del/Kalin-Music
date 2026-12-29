package com.kalin.music.data.online

import com.kalin.music.data.db.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

/**
 * Cliente de búsqueda y tendencias de YouTube Music (solo catálogo/metadatos).
 * La reproducción de pistas `ytmusic://` ya NO extrae enlaces directos de
 * googlevideo.com ni usa clientes falsificados: se delega íntegramente al
 * reproductor oficial YouTube IFrame Player API (`YouTubeEmbedPlayer`).
 */
object YouTubeMusicClient {

    const val URI_SCHEME = "ytmusic://"
    private const val SEARCH_URL = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
    private const val NEXT_URL = "https://music.youtube.com/youtubei/v1/next?prettyPrint=false"
    private const val SONGS_FILTER_PARAMS = "EgWKAQIIAWoKEAMQBBAJEAoQBQ=="
    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"

    private val json = Json { ignoreUnknownKeys = true }

    private val aquaPalette = listOf(
        0xFF15D8D6L,
        0xFF1198A6L,
        0xFF22D3EEL,
        0xFF0E6C7AL,
        0xFFA855F7L,
        0xFF2DD4BFL,
    )

    private val durationRegex = Regex("""^\d{1,2}:\d{2}(:\d{2})?$""")
    private val googleThumbSizeRegex = Regex("""=w\d+-h\d+[^&]*$""")
    private val ignoredMetaWords = setOf(
        "canción", "cancion", "song", "video", "vídeo", "sencillo", "single",
        "álbum", "album", "ep", "podcast", "episodio", "episode", "lista", "playlist",
    )

    fun extractVideoId(uri: String): String? =
        if (uri.startsWith(URI_SCHEME)) uri.removePrefix(URI_SCHEME).takeIf { it.isNotBlank() } else null

    suspend fun searchSongs(query: String, limit: Int = 25): Result<List<SongEntity>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext Result.success(emptyList())
            runCatching {
                val songsOnly = performSearch(clean, useSongsFilter = true, limit = limit)
                if (songsOnly.size >= 5) {
                    songsOnly.take(limit)
                } else {
                    val broad = performSearch(clean, useSongsFilter = false, limit = limit)
                    val merged = LinkedHashMap<String, SongEntity>()
                    (songsOnly + broad).forEach { merged.putIfAbsent(it.id, it) }
                    merged.values.take(limit)
                }
            }
        }

    suspend fun fetchTrending(genre: String? = null, limit: Int = 18): Result<List<SongEntity>> =
        withContext(Dispatchers.IO) {
            val q = when {
                genre.isNullOrBlank() || genre.equals("All", true) || genre.equals("Todo", true) ->
                    "Éxitos latinos hoy"
                else -> "$genre éxitos"
            }
            searchSongs(q, limit = limit)
        }

    /**
     * Obtiene sugerencias de reproducción automática del mismo género / estilo y artistas
     * relacionados usando la estación Radio oficial de YouTube Music (`RDAMVM<videoId>`).
     * Si el panel devuelve pocas pistas, complementa con una búsqueda de artistas similares.
     */
    suspend fun fetchRelatedRadioSongs(
        videoId: String,
        artist: String,
        title: String,
        excludeIds: Set<String> = emptySet(),
        limit: Int = 20,
    ): Result<List<SongEntity>> = withContext(Dispatchers.IO) {
        val cleanVideoId = videoId.trim()
        if (cleanVideoId.isEmpty()) return@withContext Result.success(emptyList())
        val cleanArtist = artist.trim()
            .takeIf { it.isNotEmpty() && !it.equals("Artista de YouTube", ignoreCase = true) }
            .orEmpty()
        val genreLabel = if (cleanArtist.isNotEmpty()) "Similar a $cleanArtist" else "Radio similar"
        val blockedIds = excludeIds + "yt_$cleanVideoId"

        runCatching {
            val radioMerged = LinkedHashMap<String, SongEntity>()
            val seenKeys = mutableSetOf<String>()
            val seedTitleKey = title.trim().lowercase()

            fun addIfUnique(song: SongEntity, label: String = genreLabel) {
                if (radioMerged.size >= limit) return
                if (song.id in blockedIds || song.id == "yt_$cleanVideoId") return
                val dedupeKey = "${song.title.trim().lowercase()}|${song.artist.trim().lowercase()}"
                if (seedTitleKey.isNotEmpty() &&
                    song.title.trim().lowercase() == seedTitleKey &&
                    (cleanArtist.isEmpty() || song.artist.equals(cleanArtist, ignoreCase = true))
                ) {
                    return
                }
                if (!seenKeys.add(dedupeKey)) return
                radioMerged.putIfAbsent(song.id, song.copy(genre = label))
            }

            runCatching {
                performNextRadio(
                    videoId = cleanVideoId,
                    genreLabel = genreLabel,
                    limit = limit + 6,
                )
            }.getOrNull()?.forEach { addIfUnique(it) }

            if (radioMerged.size < 5) {
                val fallbackQueries = buildList {
                    if (cleanArtist.isNotEmpty()) {
                        add("$cleanArtist canciones similares")
                        add(cleanArtist)
                    } else if (title.isNotBlank()) {
                        add("${title.trim()} similares")
                    }
                }
                for (q in fallbackQueries) {
                    if (radioMerged.size >= limit) break
                    val found = runCatching {
                        performSearch(q, useSongsFilter = true, limit = limit)
                    }.getOrNull().orEmpty()
                    found.forEach { addIfUnique(it) }
                }
            }

            radioMerged.values.toList()
        }
    }

    private fun buildWebRemixClient(): JsonObject = JsonObject(
        mapOf(
            "clientName" to JsonPrimitive("WEB_REMIX"),
            "clientVersion" to JsonPrimitive("1.20250317.01.00"),
            "hl" to JsonPrimitive("es-419"),
            "gl" to JsonPrimitive("MX"),
        )
    )

    private fun performNextRadio(
        videoId: String,
        genreLabel: String,
        limit: Int,
    ): List<SongEntity> {
        val body = JsonObject(
            mapOf(
                "context" to JsonObject(mapOf("client" to buildWebRemixClient())),
                "videoId" to JsonPrimitive(videoId),
                "playlistId" to JsonPrimitive("RDAMVM$videoId"),
                "isAudioOnly" to JsonPrimitive(true),
                "enablePersistentPlaylistPanel" to JsonPrimitive(true),
                "tunerSettingValue" to JsonPrimitive("AUTOMIX_SETTING_NORMAL"),
            )
        )
        val responseBody = postJson(
            url = NEXT_URL,
            payload = body.toString(),
            userAgent = WEB_USER_AGENT,
            origin = "https://music.youtube.com",
        )
        val root = json.parseToJsonElement(responseBody)
        val results = LinkedHashMap<String, SongEntity>()

        fun walk(el: JsonElement) {
            if (results.size >= limit) return
            when (el) {
                is JsonObject -> {
                    el["playlistPanelVideoRenderer"]?.jsonObjectOrNull()?.let { item ->
                        parsePanelVideoItem(item, genreLabel)?.let { song ->
                            if (results.size < limit) results.putIfAbsent(song.id, song)
                        }
                    }
                    el.values.forEach { walk(it) }
                }
                is JsonArray -> el.forEach { walk(it) }
                else -> Unit
            }
        }
        walk(root)
        return results.values.toList()
    }

    private fun parsePanelVideoItem(item: JsonObject, genreLabel: String): SongEntity? {
        val videoId = item.stringAt("videoId")
            ?: item["navigationEndpoint"]?.jsonObjectOrNull()
                ?.get("watchEndpoint")?.jsonObjectOrNull()
                ?.stringAt("videoId")
            ?: return null
        if (videoId.length < 6) return null

        val title = item["title"]?.jsonObjectOrNull()?.let {
            it.runsText().ifBlank { it.stringAt("simpleText").orEmpty() }
        }.orEmpty()
        if (title.isBlank()) return null

        val bylineRuns = item["shortBylineText"]?.jsonObjectOrNull()?.runsList()
            ?.takeIf { it.isNotEmpty() }
            ?: item["longBylineText"]?.jsonObjectOrNull()?.runsList().orEmpty()
        val lengthText = item["lengthText"]?.jsonObjectOrNull()?.let {
            it.stringAt("simpleText") ?: it.runsText()
        }.orEmpty()

        val meta = parseSubtitleParts(
            if (lengthText.isNotBlank()) bylineRuns + listOf(" • ", lengthText) else bylineRuns
        )
        val art = extractThumbnailFromSimpleList(item["thumbnail"]?.jsonObjectOrNull())
        return buildSongEntity(
            videoId = videoId,
            title = title,
            artist = meta.artist,
            album = meta.album,
            durationMs = meta.durationMs,
            artworkUri = art,
            genreLabel = genreLabel,
        )
    }

    private fun performSearch(
        query: String,
        useSongsFilter: Boolean,
        limit: Int,
    ): List<SongEntity> {
        val bodyMap = mutableMapOf<String, JsonElement>(
            "context" to JsonObject(mapOf("client" to buildWebRemixClient())),
            "query" to JsonPrimitive(query),
        )
        if (useSongsFilter) {
            bodyMap["params"] = JsonPrimitive(SONGS_FILTER_PARAMS)
        }
        val responseBody = postJson(
            url = SEARCH_URL,
            payload = JsonObject(bodyMap).toString(),
            userAgent = WEB_USER_AGENT,
            origin = "https://music.youtube.com",
        )
        val root = json.parseToJsonElement(responseBody)
        val results = LinkedHashMap<String, SongEntity>()

        fun addSong(song: SongEntity?) {
            if (song != null && results.size < limit) {
                results.putIfAbsent(song.id, song)
            }
        }

        fun walk(el: JsonElement) {
            if (results.size >= limit) return
            when (el) {
                is JsonObject -> {
                    el["musicCardShelfRenderer"]?.jsonObjectOrNull()?.let { card ->
                        addSong(parseTopCard(card))
                    }
                    el["musicResponsiveListItemRenderer"]?.jsonObjectOrNull()?.let { item ->
                        addSong(parseResponsiveItem(item))
                    }
                    el.values.forEach { walk(it) }
                }
                is JsonArray -> el.forEach { walk(it) }
                else -> Unit
            }
        }
        walk(root)
        return results.values.toList()
    }

    private fun parseTopCard(card: JsonObject): SongEntity? {
        val onTap = card["onTap"]?.jsonObjectOrNull()
        val videoId = onTap?.get("watchEndpoint")?.jsonObjectOrNull()?.stringAt("videoId")
            ?: card["buttons"]?.jsonArrayOrNull()
                ?.firstNotNullOfOrNull {
                    it.jsonObjectOrNull()?.get("buttonRenderer")?.jsonObjectOrNull()
                        ?.get("command")?.jsonObjectOrNull()
                        ?.get("watchEndpoint")?.jsonObjectOrNull()
                        ?.stringAt("videoId")
                }
            ?: return null
        if (videoId.length < 6) return null

        val title = card["title"]?.jsonObjectOrNull()?.runsText().orEmpty()
        if (title.isBlank()) return null
        val subtitleRuns = card["subtitle"]?.jsonObjectOrNull()?.runsList().orEmpty()
        val meta = parseSubtitleParts(subtitleRuns)
        val art = extractBestThumb(card["thumbnail"]?.jsonObjectOrNull())
        return buildSongEntity(videoId, title, meta.artist, meta.album, meta.durationMs, art)
    }

    private fun parseResponsiveItem(item: JsonObject): SongEntity? {
        val videoId = item["playlistItemData"]?.jsonObjectOrNull()?.stringAt("videoId")
            ?: item["overlay"]?.jsonObjectOrNull()
                ?.get("musicItemThumbnailOverlayRenderer")?.jsonObjectOrNull()
                ?.get("content")?.jsonObjectOrNull()
                ?.get("musicPlayButtonRenderer")?.jsonObjectOrNull()
                ?.get("playNavigationEndpoint")?.jsonObjectOrNull()
                ?.get("watchEndpoint")?.jsonObjectOrNull()
                ?.stringAt("videoId")
            ?: item["flexColumns"]?.jsonArrayOrNull()
                ?.firstOrNull()?.jsonObjectOrNull()
                ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
                ?.get("text")?.jsonObjectOrNull()
                ?.get("runs")?.jsonArrayOrNull()
                ?.firstNotNullOfOrNull {
                    it.jsonObjectOrNull()?.get("navigationEndpoint")?.jsonObjectOrNull()
                        ?.get("watchEndpoint")?.jsonObjectOrNull()
                        ?.stringAt("videoId")
                }
            ?: return null
        if (videoId.length < 6) return null

        val flex = item["flexColumns"]?.jsonArrayOrNull().orEmpty()
        val title = flex.getOrNull(0)?.jsonObjectOrNull()
            ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
            ?.get("text")?.jsonObjectOrNull()?.runsText().orEmpty()
        if (title.isBlank()) return null

        val subtitleRuns = flex.getOrNull(1)?.jsonObjectOrNull()
            ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
            ?.get("text")?.jsonObjectOrNull()?.runsList().orEmpty()
        val fixedRuns = item["fixedColumns"]?.jsonArrayOrNull()
            ?.firstOrNull()?.jsonObjectOrNull()
            ?.get("musicResponsiveListItemFixedColumnRenderer")?.jsonObjectOrNull()
            ?.get("text")?.jsonObjectOrNull()?.runsList().orEmpty()

        val meta = parseSubtitleParts(
            if (fixedRuns.isNotEmpty()) subtitleRuns + " • " + fixedRuns else subtitleRuns
        )
        val art = extractBestThumb(item["thumbnail"]?.jsonObjectOrNull())
        return buildSongEntity(videoId, title, meta.artist, meta.album, meta.durationMs, art)
    }

    private data class ParsedMeta(
        val artist: String,
        val album: String,
        val durationMs: Long,
    )

    private fun parseSubtitleParts(runs: List<String>): ParsedMeta {
        val parts = runs.joinToString("")
            .split("•")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        var durationMs = 0L
        val meaningful = mutableListOf<String>()
        for (part in parts) {
            val lower = part.lowercase()
            when {
                durationRegex.matches(part) -> durationMs = parseDurationMs(part)
                lower in ignoredMetaWords -> Unit
                lower.contains("vistas") || lower.contains("views") || lower.contains("reproducciones") -> Unit
                lower.matches(Regex("""^\d{4}$""")) -> Unit
                else -> meaningful.add(part)
            }
        }
        val artist = meaningful.getOrNull(0)?.ifBlank { null } ?: "Artista de YouTube"
        val album = meaningful.getOrNull(1)?.ifBlank { null } ?: "YouTube Music"
        return ParsedMeta(artist = artist, album = album, durationMs = durationMs)
    }

    private fun parseDurationMs(text: String): Long {
        val nums = text.split(":").mapNotNull { it.toLongOrNull() }
        return when (nums.size) {
            2 -> (nums[0] * 60L + nums[1]) * 1000L
            3 -> (nums[0] * 3600L + nums[1] * 60L + nums[2]) * 1000L
            else -> 0L
        }
    }

    private fun extractBestThumb(thumbContainer: JsonObject?): String? {
        val thumbObj = thumbContainer
            ?.get("musicThumbnailRenderer")?.jsonObjectOrNull()
            ?.get("thumbnail")?.jsonObjectOrNull()
        return extractThumbnailFromSimpleList(thumbObj)
    }

    private fun extractThumbnailFromSimpleList(thumbObj: JsonObject?): String? {
        val list = thumbObj?.get("thumbnails")?.jsonArrayOrNull() ?: return null
        val url = list.mapNotNull { it.jsonObjectOrNull()?.stringAt("url") }
            .lastOrNull() ?: return null
        return if (url.contains("googleusercontent.com") && googleThumbSizeRegex.containsMatchIn(url)) {
            url.replace(googleThumbSizeRegex, "=w544-h544-l90-rj")
        } else {
            url
        }
    }

    private fun buildSongEntity(
        videoId: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        artworkUri: String?,
        genreLabel: String = "YouTube Music",
    ): SongEntity {
        val accent = aquaPalette[abs(videoId.hashCode()) % aquaPalette.size]
        return SongEntity(
            id = "yt_$videoId",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs.coerceAtLeast(0L),
            uri = "$URI_SCHEME$videoId",
            artworkUri = artworkUri,
            genre = genreLabel,
            formatLabel = "YT",
            sampleRateHz = 44100,
            bitrateKbps = 0,
            isBuiltInSample = false,
            accentHex = accent,
        )
    }

    private fun postJson(
        url: String,
        payload: String,
        userAgent: String,
        origin: String,
    ): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 9000
            readTimeout = 12000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", "es-419,es;q=0.9,en;q=0.5")
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Origin", origin)
            setRequestProperty("Referer", "$origin/")
        }
        return try {
            conn.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payload) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                error("HTTP $code")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun JsonElement.jsonObjectOrNull(): JsonObject? = this as? JsonObject
    private fun JsonElement.jsonArrayOrNull(): JsonArray? = this as? JsonArray
    private fun JsonObject.stringAt(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.runsList(): List<String> =
        this["runs"]?.jsonArrayOrNull()
            ?.mapNotNull { it.jsonObjectOrNull()?.stringAt("text") }
            .orEmpty()

    private fun JsonObject.runsText(): String = runsList().joinToString("").trim()
}
