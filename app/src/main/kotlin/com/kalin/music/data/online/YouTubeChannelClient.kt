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
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

data class YouTubeChannelInfo(
    val channelId: String = "",
    val name: String = YouTubeChannelClient.DEFAULT_CHANNEL_NAME,
    val handle: String = YouTubeChannelClient.DEFAULT_CHANNEL_HANDLE,
    val channelUrl: String = YouTubeChannelClient.DEFAULT_CHANNEL_URL,
    val subscribeUrl: String = YouTubeChannelClient.DEFAULT_SUBSCRIBE_URL,
    val avatarUrl: String? = null,
    val subscriberText: String? = null,
    val videoCountText: String? = null,
    val videos: List<SongEntity> = emptyList(),
)

/**
 * Obtiene el perfil público y las canciones/videos subidos al canal oficial del creador
 * (`DISTRITO MUSIC 37` / `@CarlosArevalo-ll9ui`) sin API keys ni login:
 * 1. Resuelve el `channelId` (`UC...`) mediante InnerTube `resolve_url` o metadatos HTML públicos.
 * 2. Carga los videos subidos vía InnerTube `browse` (pestaña Videos) y, como respaldo,
 *    el feed RSS oficial público de YouTube (`feeds/videos.xml?channel_id=...`).
 *
 * Cada canción usa `ytmusic://<videoId>` para reproducirse en el reproductor oficial
 * YouTube IFrame Player API (`YouTubeEmbedPlayer`), sumando audiencia real al canal.
 */
object YouTubeChannelClient {

    const val DEFAULT_CHANNEL_NAME = "DISTRITO MUSIC 37"
    const val DEFAULT_CHANNEL_HANDLE = "@CarlosArevalo-ll9ui"
    const val DEFAULT_CHANNEL_URL = "https://www.youtube.com/@CarlosArevalo-ll9ui"
    const val DEFAULT_SUBSCRIBE_URL = "https://www.youtube.com/@CarlosArevalo-ll9ui?sub_confirmation=1"

    private const val RESOLVE_URL_ENDPOINT =
        "https://www.youtube.com/youtubei/v1/navigation/resolve_url?prettyPrint=false"
    private const val BROWSE_ENDPOINT =
        "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false"
    private const val VIDEOS_TAB_PARAMS = "EgZ2aWRlb3PyBgQKAjoA"
    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"

    private val json = Json { ignoreUnknownKeys = true }
    private val durationRegex = Regex("""^\d{1,2}:\d{2}(:\d{2})?$""")
    private val channelIdRegex = Regex("""(?:channelId|externalId)"\s*:\s*"(UC[a-zA-Z0-9_-]{20,})"""")
    private val canonicalChannelRegex = Regex("""youtube\.com/channel/(UC[a-zA-Z0-9_-]{20,})""")
    private val ogImageRegex = Regex("""<meta\s+property="og:image"\s+content="([^"]+)"""")

    private val aquaPalette = listOf(
        0xFF00C9C9L,
        0xFFB000D8L,
        0xFF15D8D6L,
        0xFF22D3EEL,
        0xFF7C3AEDL,
    )

    suspend fun fetchChannel(
        handleUrl: String = DEFAULT_CHANNEL_URL,
        limit: Int = 24,
    ): Result<YouTubeChannelInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolved = resolveChannelIdAndAvatar(handleUrl)
            val channelId = resolved.channelId
            if (channelId.isNullOrBlank()) {
                error("No se pudo obtener el ID del canal de YouTube.")
            }

            var name = resolved.name ?: DEFAULT_CHANNEL_NAME
            var avatarUrl = resolved.avatarUrl
            var subscriberText: String? = null
            var videoCountText: String? = null
            val videos = LinkedHashMap<String, SongEntity>()

            // 1. InnerTube browse (pestaña Videos + encabezado real del canal)
            runCatching {
                val browse = fetchViaBrowse(channelId = channelId, fallbackName = name, limit = limit)
                if (!browse.name.isNullOrBlank()) name = browse.name
                if (!browse.avatarUrl.isNullOrBlank()) avatarUrl = browse.avatarUrl
                if (!browse.subscriberText.isNullOrBlank()) subscriberText = browse.subscriberText
                if (!browse.videoCountText.isNullOrBlank()) videoCountText = browse.videoCountText
                browse.videos.forEach { videos.putIfAbsent(it.id, it) }
            }

            // 2. Respaldo RSS público oficial de YouTube (últimas 15 subidas)
            if (videos.isEmpty()) {
                runCatching {
                    val rssVideos = fetchViaRss(channelId = channelId, fallbackChannelName = name, limit = limit)
                    rssVideos.forEach { videos.putIfAbsent(it.id, it) }
                }
            }

            YouTubeChannelInfo(
                channelId = channelId,
                name = name,
                handle = DEFAULT_CHANNEL_HANDLE,
                channelUrl = handleUrl,
                subscribeUrl = "$handleUrl?sub_confirmation=1",
                avatarUrl = avatarUrl,
                subscriberText = subscriberText,
                videoCountText = videoCountText,
                videos = videos.values.take(limit),
            )
        }
    }

    private data class ResolvedHeader(
        val channelId: String?,
        val name: String? = null,
        val avatarUrl: String? = null,
    )

    private fun resolveChannelIdAndAvatar(handleUrl: String): ResolvedHeader {
        // Intentar primero resolve_url de InnerTube (rápido y limpio)
        val viaInnerTube = runCatching {
            val payload = JsonObject(
                mapOf(
                    "context" to JsonObject(mapOf("client" to buildWebClient())),
                    "url" to JsonPrimitive(handleUrl),
                )
            ).toString()
            val body = postJson(RESOLVE_URL_ENDPOINT, payload)
            val root = json.parseToJsonElement(body).jsonObjectOrNull()
            val id = root?.get("endpoint")?.jsonObjectOrNull()
                ?.get("browseEndpoint")?.jsonObjectOrNull()
                ?.stringAt("browseId")
            id?.takeIf { it.startsWith("UC") }
        }.getOrNull()

        if (!viaInnerTube.isNullOrBlank()) {
            return ResolvedHeader(channelId = viaInnerTube)
        }

        // Respaldo: leer metadatos HTML públicos del perfil
        val html = getText("$handleUrl?hl=es-419")
        val id = channelIdRegex.find(html)?.groupValues?.getOrNull(1)
            ?: canonicalChannelRegex.find(html)?.groupValues?.getOrNull(1)
        val ogImage = ogImageRegex.find(html)?.groupValues?.getOrNull(1)
            ?.replace("&amp;", "&")
        return ResolvedHeader(channelId = id, avatarUrl = ogImage)
    }

    private data class BrowseResult(
        val name: String?,
        val avatarUrl: String?,
        val subscriberText: String?,
        val videoCountText: String?,
        val videos: List<SongEntity>,
    )

    private fun fetchViaBrowse(channelId: String, fallbackName: String, limit: Int): BrowseResult {
        val payload = JsonObject(
            mapOf(
                "context" to JsonObject(mapOf("client" to buildWebClient())),
                "browseId" to JsonPrimitive(channelId),
                "params" to JsonPrimitive(VIDEOS_TAB_PARAMS),
            )
        ).toString()
        val body = postJson(BROWSE_ENDPOINT, payload)
        val root = json.parseToJsonElement(body)

        var channelName: String? = null
        var avatarUrl: String? = null
        var subscriberText: String? = null
        var videoCountText: String? = null
        val videos = LinkedHashMap<String, SongEntity>()

        fun extractHeader(obj: JsonObject) {
            obj["c4TabbedHeaderRenderer"]?.jsonObjectOrNull()?.let { header ->
                header.stringAt("title")?.takeIf { it.isNotBlank() }?.let { channelName = it }
                header["avatar"]?.jsonObjectOrNull()?.bestThumbUrl()?.let { avatarUrl = it }
                header["subscriberCountText"]?.jsonObjectOrNull()?.let {
                    (it.stringAt("simpleText") ?: it.runsText()).takeIf { s -> s.isNotBlank() }?.let { s ->
                        subscriberText = s
                    }
                }
                header["videosCountText"]?.jsonObjectOrNull()?.let {
                    (it.stringAt("simpleText") ?: it.runsText()).takeIf { s -> s.isNotBlank() }?.let { s ->
                        videoCountText = s
                    }
                }
            }
            obj["pageHeaderViewModel"]?.jsonObjectOrNull()?.let { header ->
                header["title"]?.jsonObjectOrNull()
                    ?.get("dynamicTextViewModel")?.jsonObjectOrNull()
                    ?.get("text")?.jsonObjectOrNull()
                    ?.stringAt("content")
                    ?.takeIf { it.isNotBlank() }
                    ?.let { channelName = it }

                header["image"]?.jsonObjectOrNull()
                    ?.get("decoratedAvatarViewModel")?.jsonObjectOrNull()
                    ?.get("avatar")?.jsonObjectOrNull()
                    ?.get("avatarViewModel")?.jsonObjectOrNull()
                    ?.get("image")?.jsonObjectOrNull()
                    ?.get("sources")?.jsonArrayOrNull()
                    ?.mapNotNull { it.jsonObjectOrNull()?.stringAt("url") }
                    ?.lastOrNull()
                    ?.let { avatarUrl = it }

                val metaRows = header["metadata"]?.jsonObjectOrNull()
                    ?.get("contentMetadataViewModel")?.jsonObjectOrNull()
                    ?.get("metadataRows")?.jsonArrayOrNull().orEmpty()
                metaRows.forEach { row ->
                    row.jsonObjectOrNull()?.get("metadataParts")?.jsonArrayOrNull()?.forEach { part ->
                        val text = part.jsonObjectOrNull()
                            ?.get("text")?.jsonObjectOrNull()
                            ?.stringAt("content")
                            ?.trim()
                            .orEmpty()
                        val lower = text.lowercase()
                        when {
                            lower.contains("suscriptor") || lower.contains("subscriber") ->
                                subscriberText = text
                            lower.contains("video") || lower.contains("vídeo") ->
                                videoCountText = text
                        }
                    }
                }
            }
        }

        fun walk(el: JsonElement) {
            when (el) {
                is JsonObject -> {
                    if (channelName == null || avatarUrl == null || subscriberText == null) {
                        extractHeader(el)
                    }
                    if (videos.size < limit) {
                        el["videoRenderer"]?.jsonObjectOrNull()?.let { vr ->
                            parseVideoRenderer(vr, channelName ?: fallbackName)?.let { song ->
                                videos.putIfAbsent(song.id, song)
                            }
                        }
                    }
                    el.values.forEach { walk(it) }
                }
                is JsonArray -> el.forEach { walk(it) }
                else -> Unit
            }
        }
        walk(root)

        return BrowseResult(
            name = channelName,
            avatarUrl = avatarUrl,
            subscriberText = subscriberText,
            videoCountText = videoCountText,
            videos = videos.values.toList(),
        )
    }

    private fun parseVideoRenderer(vr: JsonObject, channelName: String): SongEntity? {
        val videoId = vr.stringAt("videoId")?.takeIf { it.length >= 6 } ?: return null
        val title = vr["title"]?.jsonObjectOrNull()?.let {
            it.runsText().ifBlank { it.stringAt("simpleText").orEmpty() }
        }.orEmpty()
        if (title.isBlank()) return null

        val lengthStr = vr["lengthText"]?.jsonObjectOrNull()?.let {
            it.stringAt("simpleText") ?: it.runsText()
        }.orEmpty().trim()
        val durationMs = if (durationRegex.matches(lengthStr)) parseDurationMs(lengthStr) else 0L
        val thumb = vr["thumbnail"]?.jsonObjectOrNull()?.bestThumbUrl()
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        return buildChannelSong(
            videoId = videoId,
            title = title,
            channelName = channelName,
            durationMs = durationMs,
            artworkUri = thumb,
        )
    }

    private fun fetchViaRss(channelId: String, fallbackChannelName: String, limit: Int): List<SongEntity> {
        val xml = getText("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        val songs = mutableListOf<SongEntity>()
        var inEntry = false
        var currentVideoId: String? = null
        var currentTitle: String? = null
        var currentAuthor: String? = null
        var currentThumb: String? = null
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT && songs.size < limit) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "entry" -> {
                        inEntry = true
                        currentVideoId = null
                        currentTitle = null
                        currentAuthor = null
                        currentThumb = null
                    }
                    "yt:videoId" -> if (inEntry) currentVideoId = parser.nextText().trim()
                    "title" -> if (inEntry && currentTitle == null) currentTitle = parser.nextText().trim()
                    "name" -> if (inEntry && currentAuthor == null) currentAuthor = parser.nextText().trim()
                    "media:thumbnail" -> if (inEntry) {
                        currentThumb = parser.getAttributeValue(null, "url")?.trim()
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name == "entry" && inEntry) {
                    inEntry = false
                    val vid = currentVideoId
                    val ttl = currentTitle
                    if (!vid.isNullOrBlank() && !ttl.isNullOrBlank()) {
                        songs.add(
                            buildChannelSong(
                                videoId = vid,
                                title = ttl,
                                channelName = currentAuthor?.ifBlank { null } ?: fallbackChannelName,
                                durationMs = 0L,
                                artworkUri = currentThumb ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                            )
                        )
                    }
                }
            }
            event = parser.next()
        }
        return songs
    }

    private fun buildChannelSong(
        videoId: String,
        title: String,
        channelName: String,
        durationMs: Long,
        artworkUri: String,
    ): SongEntity {
        val accent = aquaPalette[abs(videoId.hashCode()) % aquaPalette.size]
        return SongEntity(
            id = "yt_$videoId",
            title = title,
            artist = channelName,
            album = DEFAULT_CHANNEL_NAME,
            durationMs = durationMs.coerceAtLeast(0L),
            uri = "${YouTubeMusicClient.URI_SCHEME}$videoId",
            artworkUri = artworkUri,
            genre = DEFAULT_CHANNEL_NAME,
            formatLabel = "YT",
            sampleRateHz = 44100,
            bitrateKbps = 0,
            isBuiltInSample = false,
            accentHex = accent,
        )
    }

    private fun buildWebClient(): JsonObject = JsonObject(
        mapOf(
            "clientName" to JsonPrimitive("WEB"),
            "clientVersion" to JsonPrimitive("2.20250317.01.00"),
            "hl" to JsonPrimitive("es-419"),
            "gl" to JsonPrimitive("MX"),
        )
    )

    private fun parseDurationMs(text: String): Long {
        val nums = text.split(":").mapNotNull { it.toLongOrNull() }
        return when (nums.size) {
            2 -> (nums[0] * 60L + nums[1]) * 1000L
            3 -> (nums[0] * 3600L + nums[1] * 60L + nums[2]) * 1000L
            else -> 0L
        }
    }

    private fun getText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 12000
            instanceFollowRedirects = true
            setRequestProperty("Accept-Language", "es-419,es;q=0.9,en;q=0.5")
            setRequestProperty("User-Agent", WEB_USER_AGENT)
            setRequestProperty("Cookie", "CONSENT=YES+cb.20230531-04-p0.en+FX+908")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code")
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun postJson(url: String, payload: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 9000
            readTimeout = 12000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", "es-419,es;q=0.9,en;q=0.5")
            setRequestProperty("User-Agent", WEB_USER_AGENT)
            setRequestProperty("Origin", "https://www.youtube.com")
            setRequestProperty("Referer", "https://www.youtube.com/")
        }
        return try {
            conn.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payload) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code")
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

    private fun JsonObject.bestThumbUrl(): String? =
        this["thumbnails"]?.jsonArrayOrNull()
            ?.mapNotNull { it.jsonObjectOrNull()?.stringAt("url") }
            ?.lastOrNull()
}
