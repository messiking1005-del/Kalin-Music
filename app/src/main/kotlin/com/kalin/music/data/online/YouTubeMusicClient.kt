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
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class ResolvedStream(
    val url: String,
    val userAgent: String,
    val sampleRateHz: Int,
    val bitrateKbps: Int,
    val formatLabel: String,
    val expiresAtMs: Long,
)

/**
 * Unauthenticated YouTube Music InnerTube client (no login, no API key).
 * - Uses WEB_REMIX /youtubei/v1/search for live catalog search & trending songs.
 * - Lazily resolves playable direct audio streams via InnerTube /youtubei/v1/player
 *   using a multi-client cascade (ANDROID_VR -> IOS -> ANDROID -> TVHTML5_SIMPLY_EMBEDDED_PLAYER).
 */
object YouTubeMusicClient {

    const val URI_SCHEME = "ytmusic://"
    private const val SEARCH_URL = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
    private const val PLAYER_URL = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
    private const val SONGS_FILTER_PARAMS = "EgWKAQIIAWoKEAMQBBAJEAoQBQ=="
    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"

    private val json = Json { ignoreUnknownKeys = true }
    private val streamCache = ConcurrentHashMap<String, ResolvedStream>()

    private val aquaPalette = listOf(
        0xFF15D8D6L,
        0xFF1198A6L,
        0xFF22D3EEL,
        0xFF0E6C7AL,
        0xFFA855F7L,
        0xFF2DD4BFL,
    )

    private val durationRegex = Regex("""^\d{1,2}:\d{2}(:\d{2})?$""")
    private val expireRegex = Regex("""[?&]expire=(\d+)""")
    private val googleThumbSizeRegex = Regex("""=w\d+-h\d+[^&]*$""")
    private val ignoredMetaWords = setOf(
        "canción", "cancion", "song", "video", "vídeo", "sencillo", "single",
        "álbum", "album", "ep", "podcast", "episodio", "episode", "lista", "playlist",
    )

    private data class InnerTubeClientProfile(
        val name: String,
        val version: String,
        val userAgent: String,
        val extraFields: Map<String, JsonElement>,
    )

    private val playerProfiles = listOf(
        InnerTubeClientProfile(
            name = "ANDROID_VR",
            version = "1.60.19",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            extraFields = mapOf(
                "androidSdkVersion" to JsonPrimitive(32),
                "osName" to JsonPrimitive("Android"),
                "osVersion" to JsonPrimitive("12L"),
                "deviceMake" to JsonPrimitive("Oculus"),
                "deviceModel" to JsonPrimitive("Quest 3"),
            ),
        ),
        InnerTubeClientProfile(
            name = "IOS",
            version = "20.10.4",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            extraFields = mapOf(
                "deviceMake" to JsonPrimitive("Apple"),
                "deviceModel" to JsonPrimitive("iPhone16,2"),
                "osName" to JsonPrimitive("iPhone"),
                "osVersion" to JsonPrimitive("18.3.2.22D82"),
            ),
        ),
        InnerTubeClientProfile(
            name = "ANDROID",
            version = "20.10.38",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 11) gzip",
            extraFields = mapOf(
                "androidSdkVersion" to JsonPrimitive(30),
                "osName" to JsonPrimitive("Android"),
                "osVersion" to JsonPrimitive("11"),
            ),
        ),
        InnerTubeClientProfile(
            name = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
            version = "2.0",
            userAgent = WEB_USER_AGENT,
            extraFields = emptyMap(),
        ),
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

    suspend fun resolveAudioStream(
        videoId: String,
        forceRefresh: Boolean = false,
    ): Result<ResolvedStream> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = streamCache[videoId]
            if (cached != null && cached.expiresAtMs > now + 30_000L) {
                return@withContext Result.success(cached)
            }
        }

        var lastError: String? = null
        for (profile in playerProfiles) {
            val attempt = runCatching { requestPlayerStream(videoId, profile) }
            if (attempt.isSuccess) {
                val resolved = attempt.getOrNull()
                if (resolved != null) {
                    streamCache[videoId] = resolved
                    return@withContext Result.success(resolved)
                }
            } else {
                lastError = attempt.exceptionOrNull()?.message
            }
        }

        Result.failure(
            IllegalStateException(
                lastError
                    ?: "YouTube no permitió reproducir esta pista ahora. Prueba otra versión o revisa si tienes VPN activa."
            )
        )
    }

    fun invalidateStream(videoId: String) {
        streamCache.remove(videoId)
    }

    private fun performSearch(
        query: String,
        useSongsFilter: Boolean,
        limit: Int,
    ): List<SongEntity> {
        val client = JsonObject(
            mapOf(
                "clientName" to JsonPrimitive("WEB_REMIX"),
                "clientVersion" to JsonPrimitive("1.20250317.01.00"),
                "hl" to JsonPrimitive("es-419"),
                "gl" to JsonPrimitive("MX"),
            )
        )
        val bodyMap = mutableMapOf<String, JsonElement>(
            "context" to JsonObject(mapOf("client" to client)),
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

        val meta = parseSubtitleParts(subtitleRuns + fixedRuns)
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
        val list = thumbContainer
            ?.get("musicThumbnailRenderer")?.jsonObjectOrNull()
            ?.get("thumbnail")?.jsonObjectOrNull()
            ?.get("thumbnails")?.jsonArrayOrNull()
            ?: return null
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
            genre = "YouTube Music",
            formatLabel = "YT",
            sampleRateHz = 48000,
            bitrateKbps = 160,
            isBuiltInSample = false,
            accentHex = accent,
        )
    }

    private fun requestPlayerStream(
        videoId: String,
        profile: InnerTubeClientProfile,
    ): ResolvedStream? {
        val clientFields = mutableMapOf<String, JsonElement>(
            "clientName" to JsonPrimitive(profile.name),
            "clientVersion" to JsonPrimitive(profile.version),
            "hl" to JsonPrimitive("es-419"),
            "gl" to JsonPrimitive("MX"),
        )
        clientFields.putAll(profile.extraFields)

        val payload = JsonObject(
            mapOf(
                "context" to JsonObject(mapOf("client" to JsonObject(clientFields))),
                "videoId" to JsonPrimitive(videoId),
                "contentCheckOk" to JsonPrimitive(true),
                "racyCheckOk" to JsonPrimitive(true),
            )
        ).toString()

        val body = postJson(
            url = PLAYER_URL,
            payload = payload,
            userAgent = profile.userAgent,
            origin = "https://www.youtube.com",
        )
        val root = json.parseToJsonElement(body).jsonObjectOrNull() ?: return null
        val playability = root["playabilityStatus"]?.jsonObjectOrNull()
        val status = playability?.stringAt("status").orEmpty()
        if (status != "OK") {
            val reason = playability?.stringAt("reason")
            if (!reason.isNullOrBlank()) {
                throw IllegalStateException("YouTube: $reason")
            }
            return null
        }

        val streamingData = root["streamingData"]?.jsonObjectOrNull() ?: return null
        val adaptive = streamingData["adaptiveFormats"]?.jsonArrayOrNull().orEmpty()
        val audioCandidates = adaptive.mapNotNull { it.jsonObjectOrNull() }.filter { fmt ->
            val mime = fmt.stringAt("mimeType").orEmpty()
            mime.startsWith("audio/") && !fmt.stringAt("url").isNullOrBlank()
        }

        val bestAudio = audioCandidates.sortedWith(
            compareByDescending<JsonObject> {
                // Prefer M4A (AAC) for widest ExoPlayer compatibility on all Android phones
                if (it.stringAt("mimeType").orEmpty().contains("audio/mp4")) 1 else 0
            }.thenByDescending {
                it["bitrate"]?.jsonPrimitive?.intOrNull
                    ?: it["averageBitrate"]?.jsonPrimitive?.intOrNull
                    ?: 0
            }
        ).firstOrNull()

        val chosen = bestAudio ?: streamingData["formats"]?.jsonArrayOrNull()
            ?.mapNotNull { it.jsonObjectOrNull() }
            ?.firstOrNull { !it.stringAt("url").isNullOrBlank() }
            ?: return null

        val url = chosen.stringAt("url") ?: return null
        val mime = chosen.stringAt("mimeType").orEmpty()
        val bitrate = ((chosen["bitrate"]?.jsonPrimitive?.intOrNull
            ?: chosen["averageBitrate"]?.jsonPrimitive?.intOrNull
            ?: 128000) / 1000).coerceAtLeast(64)
        val sampleRate = chosen.stringAt("audioSampleRate")?.toIntOrNull()
            ?: if (mime.contains("opus") || mime.contains("webm")) 48000 else 44100
        val label = when {
            mime.contains("opus") || mime.contains("webm") -> "OPUS"
            mime.contains("audio/mp4") -> "M4A"
            else -> "YT"
        }
        val expireSec = expireRegex.find(url)?.groupValues?.getOrNull(1)?.toLongOrNull()
        val expiresAtMs = if (expireSec != null) {
            expireSec * 1000L
        } else {
            System.currentTimeMillis() + 20 * 60_000L
        }
        return ResolvedStream(
            url = url,
            userAgent = profile.userAgent,
            sampleRateHz = sampleRate,
            bitrateKbps = bitrate,
            formatLabel = label,
            expiresAtMs = expiresAtMs,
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
            setRequestProperty("Origin", origin)
            setRequestProperty("Referer", "$origin/")
            setRequestProperty("User-Agent", userAgent)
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
