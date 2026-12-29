package com.kalin.music.data.online

import com.kalin.music.data.db.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

enum class PlaylistSource(val label: String) {
    YOUTUBE("YouTube"),
    SPOTIFY("Spotify"),
    APPLE_MUSIC("Apple Music"),
    UNKNOWN("Desconocido"),
}

data class ImportedPlaylistResult(
    val title: String,
    val description: String,
    val artworkUrl: String?,
    val source: PlaylistSource,
    val songs: List<SongEntity>,
    val unmatchedCount: Int,
)

private data class SeedTrack(val title: String, val artist: String)

/**
 * Importador real de playlists públicas desde:
 * - YouTube / YouTube Music (`playlist?list=...` o ID `PL...` / `OLAK5uy_...`)
 * - Spotify (`open.spotify.com/playlist/...` o `spotify:playlist:...`)
 * - Apple Music (`music.apple.com/.../playlist/...`)
 *
 * No requiere API keys ni inicio de sesión: lee los datos públicos de la playlist
 * y, para Spotify y Apple Music, empareja cada canción con su versión reproducible
 * en YouTube Music (`ytmusic://`).
 */
object PlaylistImporter {

    private const val YT_MUSIC_BROWSE = "https://music.youtube.com/youtubei/v1/browse?prettyPrint=false"
    private const val YT_WEB_BROWSE = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false"
    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
    private const val MAX_TRACKS = 100

    private val json = Json { ignoreUnknownKeys = true }
    private val durationRegex = Regex("""^\d{1,2}:\d{2}(:\d{2})?$""")
    private val listIdParamRegex = Regex("""[?&]list=([A-Za-z0-9_-]+)""")
    private val rawListIdRegex = Regex("""^(PL|OLAK5uy_|RD|UU|FL)[A-Za-z0-9_-]{8,}$""")
    private val spotifyIdRegex = Regex("""open\.spotify\.com/(?:intl-[a-z-]+/)?playlist/([A-Za-z0-9]+)""")
    private val spotifyUriRegex = Regex("""spotify:playlist:([A-Za-z0-9]+)""")
    private val nextDataRegex = Regex("""<script\s+id="__NEXT_DATA__"\s+type="application/json"[^>]*>([\s\S]*?)</script>""")
    private val ldJsonRegex = Regex("""<script\s+type="application/ld\+json"[^>]*>([\s\S]*?)</script>""")
    private val serializedServerDataRegex = Regex("""<script\s+type="application/json"\s+id="serialized-server-data"[^>]*>([\s\S]*?)</script>""")
    private val ogTitleRegex = Regex("""<meta\s+(?:property|name)="og:title"\s+content="([^"]+)"""")
    private val ogImageRegex = Regex("""<meta\s+(?:property|name)="og:image"\s+content="([^"]+)"""")

    private val aquaPalette = listOf(
        0xFF00C9C9L,
        0xFFB000D8L,
        0xFF15D8D6L,
        0xFF22D3EEL,
        0xFF7C3AEDL,
    )

    fun detectSource(rawUrl: String): PlaylistSource {
        val clean = rawUrl.trim()
        val lower = clean.lowercase()
        return when {
            lower.contains("spotify.com/playlist") || lower.startsWith("spotify:playlist:") ->
                PlaylistSource.SPOTIFY
            lower.contains("music.apple.com") && lower.contains("/playlist/") ->
                PlaylistSource.APPLE_MUSIC
            lower.contains("youtube.com") || lower.contains("youtu.be") || rawListIdRegex.matches(clean) ->
                PlaylistSource.YOUTUBE
            else -> PlaylistSource.UNKNOWN
        }
    }

    suspend fun importFromUrl(
        rawUrl: String,
        onProgress: (String) -> Unit = {},
    ): Result<ImportedPlaylistResult> = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (url.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Pega un enlace de playlist primero."))
        }
        runCatching {
            when (detectSource(url)) {
                PlaylistSource.YOUTUBE -> importYouTubePlaylist(url, onProgress)
                PlaylistSource.SPOTIFY -> importSpotifyPlaylist(url, onProgress)
                PlaylistSource.APPLE_MUSIC -> importAppleMusicPlaylist(url, onProgress)
                PlaylistSource.UNKNOWN ->
                    error("Enlace no reconocido. Usa un link público de YouTube, YouTube Music, Spotify o Apple Music.")
            }
        }
    }

    // ------------------------------------------------------------
    // YOUTUBE / YOUTUBE MUSIC
    // ------------------------------------------------------------
    private fun importYouTubePlaylist(
        rawUrl: String,
        onProgress: (String) -> Unit,
    ): ImportedPlaylistResult {
        val listId = extractYouTubeListId(rawUrl)
            ?: error("No se encontró el ID de la playlist de YouTube (debe incluir ?list=...).")
        onProgress("Leyendo playlist de YouTube...")

        val browseId = if (listId.startsWith("VL")) listId else "VL$listId"
        var title = "Playlist de YouTube"
        var artworkUrl: String? = null
        val songs = LinkedHashMap<String, SongEntity>()

        // 1. YouTube Music InnerTube browse
        runCatching {
            val payload = JsonObject(
                mapOf(
                    "context" to JsonObject(mapOf("client" to buildClient("WEB_REMIX", "1.20250317.01.00"))),
                    "browseId" to JsonPrimitive(browseId),
                )
            ).toString()
            val body = postJson(YT_MUSIC_BROWSE, payload, origin = "https://music.youtube.com")
            val root = json.parseToJsonElement(body)
            extractYouTubePlaylistHeader(root)?.let { (t, img) ->
                if (!t.isNullOrBlank()) title = t
                if (!img.isNullOrBlank()) artworkUrl = img
            }
            walkResponsiveItems(root, title, songs)
        }

        // 2. Respaldo: YouTube Web InnerTube browse (playlistVideoRenderer)
        if (songs.isEmpty()) {
            runCatching {
                val payload = JsonObject(
                    mapOf(
                        "context" to JsonObject(mapOf("client" to buildClient("WEB", "2.20250317.01.00"))),
                        "browseId" to JsonPrimitive(browseId),
                    )
                ).toString()
                val body = postJson(YT_WEB_BROWSE, payload, origin = "https://www.youtube.com")
                val root = json.parseToJsonElement(body)
                extractYouTubePlaylistHeader(root)?.let { (t, img) ->
                    if (!t.isNullOrBlank()) title = t
                    if (!img.isNullOrBlank()) artworkUrl = img
                }
                walkPlaylistVideoRenderers(root, title, songs)
            }
        }

        // 3. Respaldo: RSS público de playlist de YouTube
        if (songs.isEmpty()) {
            runCatching {
                val (rssTitle, rssSongs) = fetchYouTubePlaylistRss(listId)
                if (!rssTitle.isNullOrBlank()) title = rssTitle
                rssSongs.forEach { songs.putIfAbsent(it.id, it) }
            }
        }

        if (songs.isEmpty()) {
            error("No se pudieron leer canciones. Asegúrate de que la playlist sea pública o no esté listada.")
        }

        val list = songs.values.take(MAX_TRACKS)
        return ImportedPlaylistResult(
            title = title,
            description = "Importada desde YouTube (${list.size} canciones)",
            artworkUrl = artworkUrl ?: list.firstOrNull()?.artworkUri,
            source = PlaylistSource.YOUTUBE,
            songs = list,
            unmatchedCount = 0,
        )
    }

    private fun extractYouTubeListId(raw: String): String? {
        val cleaned = raw.trim()
        if (rawListIdRegex.matches(cleaned)) return cleaned
        return listIdParamRegex.find(cleaned)?.groupValues?.getOrNull(1)
    }

    private fun extractYouTubePlaylistHeader(root: JsonElement): Pair<String?, String?>? {
        var foundTitle: String? = null
        var foundThumb: String? = null
        fun walk(el: JsonElement) {
            if (foundTitle != null && foundThumb != null) return
            when (el) {
                is JsonObject -> {
                    el["musicDetailHeaderRenderer"]?.jsonObjectOrNull()?.let { h ->
                        h["title"]?.jsonObjectOrNull()?.runsText()?.takeIf { it.isNotBlank() }?.let { foundTitle = it }
                        h["thumbnail"]?.jsonObjectOrNull()?.bestNestedThumbUrl()?.let { foundThumb = it }
                    }
                    el["musicResponsiveHeaderRenderer"]?.jsonObjectOrNull()?.let { h ->
                        h["title"]?.jsonObjectOrNull()?.runsText()?.takeIf { it.isNotBlank() }?.let { foundTitle = it }
                        h["thumbnail"]?.jsonObjectOrNull()?.bestNestedThumbUrl()?.let { foundThumb = it }
                    }
                    el["playlistMetadataRenderer"]?.jsonObjectOrNull()?.let { h ->
                        h.stringAt("title")?.takeIf { it.isNotBlank() }?.let { foundTitle = it }
                    }
                    el["pageHeaderViewModel"]?.jsonObjectOrNull()?.let { h ->
                        h["title"]?.jsonObjectOrNull()?.get("dynamicTextViewModel")?.jsonObjectOrNull()
                            ?.get("text")?.jsonObjectOrNull()?.stringAt("content")
                            ?.takeIf { it.isNotBlank() }?.let { foundTitle = it }
                    }
                    el.values.forEach { walk(it) }
                }
                is JsonArray -> el.forEach { walk(it) }
                else -> Unit
            }
        }
        walk(root)
        return if (foundTitle != null || foundThumb != null) foundTitle to foundThumb else null
    }

    private fun walkResponsiveItems(
        el: JsonElement,
        playlistTitle: String,
        out: LinkedHashMap<String, SongEntity>,
    ) {
        if (out.size >= MAX_TRACKS) return
        when (el) {
            is JsonObject -> {
                el["musicResponsiveListItemRenderer"]?.jsonObjectOrNull()?.let { item ->
                    parseMusicResponsiveItem(item, playlistTitle)?.let { out.putIfAbsent(it.id, it) }
                }
                el.values.forEach { walkResponsiveItems(it, playlistTitle, out) }
            }
            is JsonArray -> el.forEach { walkResponsiveItems(it, playlistTitle, out) }
            else -> Unit
        }
    }

    private fun parseMusicResponsiveItem(item: JsonObject, playlistTitle: String): SongEntity? {
        val videoId = item["playlistItemData"]?.jsonObjectOrNull()?.stringAt("videoId")
            ?: item["overlay"]?.jsonObjectOrNull()?.get("musicItemThumbnailOverlayRenderer")?.jsonObjectOrNull()
                ?.get("content")?.jsonObjectOrNull()?.get("musicPlayButtonRenderer")?.jsonObjectOrNull()
                ?.get("playNavigationEndpoint")?.jsonObjectOrNull()?.get("watchEndpoint")?.jsonObjectOrNull()
                ?.stringAt("videoId")
            ?: return null
        if (videoId.length < 6) return null

        val flex = item["flexColumns"]?.jsonArrayOrNull().orEmpty()
        val title = flex.getOrNull(0)?.jsonObjectOrNull()
            ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
            ?.get("text")?.jsonObjectOrNull()?.runsText().orEmpty()
        if (title.isBlank()) return null

        val artist = flex.getOrNull(1)?.jsonObjectOrNull()
            ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
            ?.get("text")?.jsonObjectOrNull()?.runsText()
            ?.split("•")?.firstOrNull()?.trim().orEmpty()
            .ifBlank { "Artista de YouTube" }
        val durationText = item["fixedColumns"]?.jsonArrayOrNull()?.firstOrNull()?.jsonObjectOrNull()
            ?.get("musicResponsiveListItemFixedColumnRenderer")?.jsonObjectOrNull()
            ?.get("text")?.jsonObjectOrNull()?.runsText().orEmpty().trim()
        val durationMs = if (durationRegex.matches(durationText)) parseDurationMs(durationText) else 0L
        val thumb = item["thumbnail"]?.jsonObjectOrNull()?.bestNestedThumbUrl()
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        return buildSong(videoId, title, artist, playlistTitle, durationMs, thumb)
    }

    private fun walkPlaylistVideoRenderers(
        el: JsonElement,
        playlistTitle: String,
        out: LinkedHashMap<String, SongEntity>,
    ) {
        if (out.size >= MAX_TRACKS) return
        when (el) {
            is JsonObject -> {
                el["playlistVideoRenderer"]?.jsonObjectOrNull()?.let { vr ->
                    val vid = vr.stringAt("videoId")?.takeIf { it.length >= 6 }
                    val ttl = vr["title"]?.jsonObjectOrNull()?.let {
                        it.runsText().ifBlank { it.stringAt("simpleText").orEmpty() }
                    }.orEmpty()
                    if (vid != null && ttl.isNotBlank()) {
                        val artist = vr["shortBylineText"]?.jsonObjectOrNull()?.runsText()
                            ?.split("•")?.firstOrNull()?.trim().orEmpty()
                            .ifBlank { "Artista de YouTube" }
                        val lenStr = vr["lengthText"]?.jsonObjectOrNull()?.let {
                            it.stringAt("simpleText") ?: it.runsText()
                        }.orEmpty().trim()
                        val durMs = if (durationRegex.matches(lenStr)) parseDurationMs(lenStr) else 0L
                        val thumb = vr["thumbnail"]?.jsonObjectOrNull()?.bestNestedThumbUrl()
                            ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                        out.putIfAbsent("yt_$vid", buildSong(vid, ttl, artist, playlistTitle, durMs, thumb))
                    }
                }
                el.values.forEach { walkPlaylistVideoRenderers(it, playlistTitle, out) }
            }
            is JsonArray -> el.forEach { walkPlaylistVideoRenderers(it, playlistTitle, out) }
            else -> Unit
        }
    }

    private fun fetchYouTubePlaylistRss(listId: String): Pair<String?, List<SongEntity>> {
        val xml = getText("https://www.youtube.com/feeds/videos.xml?playlist_id=$listId")
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var feedTitle: String? = null
        val songs = mutableListOf<SongEntity>()
        var inEntry = false
        var vid: String? = null
        var ttl: String? = null
        var author: String? = null
        var thumb: String? = null
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT && songs.size < MAX_TRACKS) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "entry" -> {
                        inEntry = true; vid = null; ttl = null; author = null; thumb = null
                    }
                    "yt:videoId" -> if (inEntry) vid = parser.nextText().trim()
                    "title" -> {
                        val txt = parser.nextText().trim()
                        if (inEntry) {
                            if (ttl == null) ttl = txt
                        } else if (feedTitle == null) {
                            feedTitle = txt
                        }
                    }
                    "name" -> if (inEntry && author == null) author = parser.nextText().trim()
                    "media:thumbnail" -> if (inEntry) thumb = parser.getAttributeValue(null, "url")?.trim()
                }
                XmlPullParser.END_TAG -> if (parser.name == "entry" && inEntry) {
                    inEntry = false
                    if (!vid.isNullOrBlank() && !ttl.isNullOrBlank()) {
                        songs.add(
                            buildSong(
                                videoId = vid!!,
                                title = ttl!!,
                                artist = author?.ifBlank { null } ?: "Artista de YouTube",
                                album = feedTitle ?: "Playlist de YouTube",
                                durationMs = 0L,
                                artworkUri = thumb ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                            )
                        )
                    }
                }
            }
            event = parser.next()
        }
        return feedTitle to songs
    }

    // ------------------------------------------------------------
    // SPOTIFY (página embed pública __NEXT_DATA__, sin login ni API key)
    // ------------------------------------------------------------
    private suspend fun importSpotifyPlaylist(
        rawUrl: String,
        onProgress: (String) -> Unit,
    ): ImportedPlaylistResult {
        val playlistId = spotifyIdRegex.find(rawUrl)?.groupValues?.getOrNull(1)
            ?: spotifyUriRegex.find(rawUrl)?.groupValues?.getOrNull(1)
            ?: error("No se pudo leer el ID de la playlist de Spotify.")

        onProgress("Leyendo playlist de Spotify...")
        val html = getText("https://open.spotify.com/embed/playlist/$playlistId")
        val nextDataRaw = nextDataRegex.find(html)?.groupValues?.getOrNull(1)
            ?: error("No se pudo acceder a la playlist de Spotify. Verifica que sea pública.")

        val root = json.parseToJsonElement(nextDataRaw).jsonObjectOrNull()
        val entity = root?.get("props")?.jsonObjectOrNull()
            ?.get("pageProps")?.jsonObjectOrNull()
            ?.get("state")?.jsonObjectOrNull()
            ?.get("data")?.jsonObjectOrNull()
            ?.get("entity")?.jsonObjectOrNull()
            ?: error("Spotify no devolvió datos para esta playlist (puede ser privada o no existir).")

        val title = entity.stringAt("title") ?: entity.stringAt("name") ?: "Playlist de Spotify"
        val coverUrl = entity["coverArt"]?.jsonObjectOrNull()
            ?.get("sources")?.jsonArrayOrNull()
            ?.mapNotNull { it.jsonObjectOrNull()?.stringAt("url") }
            ?.lastOrNull()
            ?: ogImageRegex.find(html)?.groupValues?.getOrNull(1)?.decodeHtmlEntities()

        val seeds = entity["trackList"]?.jsonArrayOrNull().orEmpty().mapNotNull { item ->
            val obj = item.jsonObjectOrNull() ?: return@mapNotNull null
            val t = obj.stringAt("title")?.trim().orEmpty()
            val a = obj.stringAt("subtitle")?.trim().orEmpty()
                .replace('\u00A0', ' ')
            if (t.isNotBlank()) SeedTrack(t, a) else null
        }.take(MAX_TRACKS)

        if (seeds.isEmpty()) {
            error("La playlist de Spotify está vacía o es privada.")
        }

        val (matched, unmatched) = matchSeedsOnYouTubeMusic(seeds, onProgress)
        if (matched.isEmpty()) {
            error("Se encontraron ${seeds.size} canciones en Spotify, pero no se pudieron emparejar en YouTube Music.")
        }
        return ImportedPlaylistResult(
            title = title,
            description = buildString {
                append("Importada desde Spotify (${matched.size} de ${seeds.size})")
                if (unmatched > 0) append(" • $unmatched sin coincidencia")
            },
            artworkUrl = coverUrl ?: matched.firstOrNull()?.artworkUri,
            source = PlaylistSource.SPOTIFY,
            songs = matched,
            unmatchedCount = unmatched,
        )
    }

    // ------------------------------------------------------------
    // APPLE MUSIC (HTML público ld+json / serialized-server-data)
    // ------------------------------------------------------------
    private suspend fun importAppleMusicPlaylist(
        rawUrl: String,
        onProgress: (String) -> Unit,
    ): ImportedPlaylistResult {
        onProgress("Leyendo playlist de Apple Music...")
        val html = getText(rawUrl)
        var title = ogTitleRegex.find(html)?.groupValues?.getOrNull(1)
            ?.decodeHtmlEntities()
            ?.replace(Regex("""\s+en Apple Music$|\s+on Apple Music$"""), "")
            ?.trim()
            .orEmpty()
            .ifBlank { "Playlist de Apple Music" }
        var artworkUrl = ogImageRegex.find(html)?.groupValues?.getOrNull(1)?.decodeHtmlEntities()
        val seeds = LinkedHashMap<String, SeedTrack>()

        // 1. Parsear <script type="application/ld+json">
        ldJsonRegex.findAll(html).forEach { match ->
            val rawJson = match.groupValues[1].trim()
            runCatching {
                val el = json.parseToJsonElement(rawJson)
                parseAppleLdJson(el, seeds) { t, img ->
                    if (!t.isNullOrBlank()) title = t
                    if (!img.isNullOrBlank()) artworkUrl = img
                }
            }
        }

        // 2. Respaldo: <script id="serialized-server-data">
        if (seeds.isEmpty()) {
            serializedServerDataRegex.find(html)?.groupValues?.getOrNull(1)?.let { rawJson ->
                runCatching {
                    val el = json.parseToJsonElement(rawJson)
                    walkAppleSerializedTracks(el, seeds)
                }
            }
        }

        val seedList = seeds.values.take(MAX_TRACKS)
        if (seedList.isEmpty()) {
            error("No se pudieron leer canciones de Apple Music. Verifica que el enlace sea público.")
        }

        val (matched, unmatched) = matchSeedsOnYouTubeMusic(seedList, onProgress)
        if (matched.isEmpty()) {
            error("Se encontraron ${seedList.size} canciones en Apple Music, pero no se pudieron emparejar en YouTube Music.")
        }
        return ImportedPlaylistResult(
            title = title,
            description = buildString {
                append("Importada desde Apple Music (${matched.size} de ${seedList.size})")
                if (unmatched > 0) append(" • $unmatched sin coincidencia")
            },
            artworkUrl = artworkUrl ?: matched.firstOrNull()?.artworkUri,
            source = PlaylistSource.APPLE_MUSIC,
            songs = matched,
            unmatchedCount = unmatched,
        )
    }

    private fun parseAppleLdJson(
        el: JsonElement,
        out: LinkedHashMap<String, SeedTrack>,
        onHeader: (String?, String?) -> Unit,
    ) {
        when (el) {
            is JsonObject -> {
                val type = el.stringAt("@type").orEmpty()
                if (type.equals("MusicPlaylist", ignoreCase = true)) {
                    onHeader(el.stringAt("name"), el.stringAt("image"))
                    el["track"]?.jsonArrayOrNull()?.forEach { tEl ->
                        val tObj = tEl.jsonObjectOrNull() ?: return@forEach
                        val name = tObj.stringAt("name")?.trim().orEmpty()
                        val artist = when (val ba = tObj["byArtist"]) {
                            is JsonArray -> ba.firstOrNull()?.jsonObjectOrNull()?.stringAt("name").orEmpty()
                            is JsonObject -> ba.stringAt("name").orEmpty()
                            is JsonPrimitive -> ba.contentOrNull.orEmpty()
                            else -> ""
                        }.trim()
                        if (name.isNotBlank()) {
                            out.putIfAbsent("${name.lowercase()}|${artist.lowercase()}", SeedTrack(name, artist))
                        }
                    }
                }
                el.values.forEach { parseAppleLdJson(it, out, onHeader) }
            }
            is JsonArray -> el.forEach { parseAppleLdJson(it, out, onHeader) }
            else -> Unit
        }
    }

    private fun walkAppleSerializedTracks(
        el: JsonElement,
        out: LinkedHashMap<String, SeedTrack>,
    ) {
        if (out.size >= MAX_TRACKS) return
        when (el) {
            is JsonObject -> {
                val trackTitle = el.stringAt("title")
                val artistName = el.stringAt("artistName")
                val contentDesc = el.stringAt("contentDescriptor")?.orEmpty()
                val isSongLike = (el.stringAt("kind")?.equals("song", ignoreCase = true) == true) ||
                    (el.stringAt("trackNumber") != null) ||
                    (contentDesc != null && el.stringAt("duration") != null)
                if (isSongLike && !trackTitle.isNullOrBlank() && !artistName.isNullOrBlank()) {
                    out.putIfAbsent(
                        "${trackTitle.trim().lowercase()}|${artistName.trim().lowercase()}",
                        SeedTrack(trackTitle.trim(), artistName.trim()),
                    )
                }
                el.values.forEach { walkAppleSerializedTracks(it, out) }
            }
            is JsonArray -> el.forEach { walkAppleSerializedTracks(it, out) }
            else -> Unit
        }
    }

    // ------------------------------------------------------------
    // EMPAREJAMIENTO EN YOUTUBE MUSIC (lotes de 4 en paralelo)
    // ------------------------------------------------------------
    private suspend fun matchSeedsOnYouTubeMusic(
        seeds: List<SeedTrack>,
        onProgress: (String) -> Unit,
    ): Pair<List<SongEntity>, Int> = coroutineScope {
        val matched = LinkedHashMap<String, SongEntity>()
        var unmatched = 0
        var done = 0
        val total = seeds.size
        onProgress("Buscando $total canciones en YouTube Music...")

        seeds.chunked(4).forEach { batch ->
            val results = batch.map { seed ->
                async(Dispatchers.IO) {
                    val query = "${seed.title} ${seed.artist}".trim()
                    YouTubeMusicClient.searchSongs(query, limit = 1).getOrNull()?.firstOrNull()
                }
            }.awaitAll()

            results.forEach { song ->
                done++
                if (song != null) {
                    matched.putIfAbsent(song.id, song)
                } else {
                    unmatched++
                }
            }
            onProgress("Emparejando $done de $total canciones...")
        }
        matched.values.toList() to unmatched
    }

    // ------------------------------------------------------------
    // HELPERS
    // ------------------------------------------------------------
    private fun buildSong(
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
            uri = "${YouTubeMusicClient.URI_SCHEME}$videoId",
            artworkUri = artworkUri,
            genre = "YouTube Music",
            formatLabel = "YT",
            sampleRateHz = 44100,
            bitrateKbps = 0,
            isBuiltInSample = false,
            accentHex = accent,
        )
    }

    private fun buildClient(clientName: String, clientVersion: String): JsonObject = JsonObject(
        mapOf(
            "clientName" to JsonPrimitive(clientName),
            "clientVersion" to JsonPrimitive(clientVersion),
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
            connectTimeout = 10000
            readTimeout = 14000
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

    private fun postJson(url: String, payload: String, origin: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10000
            readTimeout = 14000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", "es-419,es;q=0.9,en;q=0.5")
            setRequestProperty("User-Agent", WEB_USER_AGENT)
            setRequestProperty("Origin", origin)
            setRequestProperty("Referer", "$origin/")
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

    private fun String.decodeHtmlEntities(): String {
        val named = this.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        val withHex = Regex("&#x([0-9A-Fa-f]+);").replace(named) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: m.value
        }
        return Regex("&#([0-9]+);").replace(withHex) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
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

    private fun JsonObject.bestNestedThumbUrl(): String? {
        this["thumbnails"]?.jsonArrayOrNull()
            ?.mapNotNull { it.jsonObjectOrNull()?.stringAt("url") }
            ?.lastOrNull()
            ?.let { return it }
        this["musicThumbnailRenderer"]?.jsonObjectOrNull()
            ?.get("thumbnail")?.jsonObjectOrNull()
            ?.bestNestedThumbUrl()
            ?.let { return it }
        this["croppedSquareThumbnailRenderer"]?.jsonObjectOrNull()
            ?.get("thumbnail")?.jsonObjectOrNull()
            ?.bestNestedThumbUrl()
            ?.let { return it }
        return null
    }
}
