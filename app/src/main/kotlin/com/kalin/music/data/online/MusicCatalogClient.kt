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
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

data class CatalogAlbumSummary(
    val browseId: String,
    val title: String,
    val artist: String,
    val yearOrType: String,
    val artworkUri: String?,
    val isSingle: Boolean = false,
)

data class ArtistDiscography(
    val artistName: String,
    val browseId: String? = null,
    val avatarUrl: String? = null,
    val subscriberText: String? = null,
    val topSongs: List<SongEntity> = emptyList(),
    val albums: List<CatalogAlbumSummary> = emptyList(),
    val singles: List<CatalogAlbumSummary> = emptyList(),
)

data class AlbumDetail(
    val browseId: String? = null,
    val title: String,
    val artist: String,
    val yearText: String? = null,
    val artworkUri: String? = null,
    val isSingle: Boolean = false,
    val tracks: List<SongEntity> = emptyList(),
)

/**
 * Cliente de catálogo musical (solo audio y metadatos) para:
 * - Discografía del artista (canciones destacadas, álbumes y sencillos/EP)
 * - Detalle del álbum al que pertenece una canción (o solo la canción si es sencillo)
 */
object MusicCatalogClient {

    private const val SEARCH_URL = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
    private const val BROWSE_URL = "https://music.youtube.com/youtubei/v1/browse?prettyPrint=false"
    private const val NEXT_URL = "https://music.youtube.com/youtubei/v1/next?prettyPrint=false"

    private const val ARTISTS_FILTER_PARAMS = "EgWKAQIgAWoKEAMQBBAJEAoQBQ=="
    private const val ALBUMS_FILTER_PARAMS = "EgWKAQIYAWoKEAMQBBAJEAoQBQ=="
    private const val SINGLES_FILTER_PARAMS = "EgWKAQIaAWoKEAMQBBAJEAoQBQ=="
    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"

    private val json = Json { ignoreUnknownKeys = true }
    private val durationRegex = Regex("""^\d{1,2}:\d{2}(:\d{2})?$""")
    private val yearRegex = Regex("""^\d{4}$""")
    private val googleThumbSizeRegex = Regex("""=w\d+-h\d+[^&]*$""")
    private val genericAlbumNames = setOf(
        "",
        "youtube music",
        "audio local",
        "stream en línea",
        "stream en linea",
        "unknown",
        "desconocido",
        "single",
        "sencillo",
        "sencillos",
        "distrito music 37",
    )
    private val ignoredMetaWords = setOf(
        "canción", "cancion", "song", "video", "vídeo", "sencillo", "single",
        "álbum", "album", "ep", "podcast", "episodio", "episode", "lista", "playlist",
    )
    private val aquaPalette = listOf(
        0xFF15D8D6L,
        0xFF1198A6L,
        0xFF22D3EEL,
        0xFF0E6C7AL,
        0xFFA855F7L,
        0xFF2DD4BFL,
    )

    fun isLikelySingleAlbum(song: SongEntity): Boolean {
        val albumClean = song.album.trim().lowercase()
        val titleClean = song.title.trim().lowercase()
        return albumClean in genericAlbumNames ||
            albumClean == titleClean ||
            albumClean.contains("(single)") ||
            albumClean.contains(" - single") ||
            albumClean.contains("(sencillo)")
    }

    suspend fun fetchArtistDiscography(
        artistName: String,
        localSongs: List<SongEntity> = emptyList(),
    ): Result<ArtistDiscography> = withContext(Dispatchers.IO) {
        val cleanArtist = artistName.trim()
        if (cleanArtist.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Artista no válido"))
        }

        runCatching {
            val localMatches = localSongs.filter {
                it.artist.contains(cleanArtist, ignoreCase = true) ||
                    cleanArtist.contains(it.artist, ignoreCase = true)
            }
            val localAlbums = localMatches
                .groupBy { it.album.trim() }
                .filterKeys { it.isNotBlank() && it.lowercase() !in genericAlbumNames }
                .map { (albumTitle, tracks) ->
                    CatalogAlbumSummary(
                        browseId = "local_album:$albumTitle|$cleanArtist",
                        title = albumTitle,
                        artist = cleanArtist,
                        yearOrType = if (tracks.size == 1) "Sencillo • Local" else "Álbum • ${tracks.size} pistas",
                        artworkUri = tracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                        isSingle = tracks.size == 1,
                    )
                }

            var resolvedName = cleanArtist
            var artistBrowseId: String? = null
            var avatarUrl: String? = null
            var subscriberText: String? = null
            val topSongs = LinkedHashMap<String, SongEntity>()
            val albums = LinkedHashMap<String, CatalogAlbumSummary>()
            val singles = LinkedHashMap<String, CatalogAlbumSummary>()

            // 1. Buscar artista oficial en YouTube Music
            runCatching {
                val found = searchArtistBrowseInfo(cleanArtist)
                artistBrowseId = found?.browseId
                if (!found?.name.isNullOrBlank()) resolvedName = found!!.name
                if (!found?.avatarUrl.isNullOrBlank()) avatarUrl = found!!.avatarUrl
            }

            // 2. Cargar discografía real desde /youtubei/v1/browse
            if (!artistBrowseId.isNullOrBlank()) {
                runCatching {
                    val browsed = browseArtist(artistBrowseId!!, resolvedName)
                    if (!browsed.artistName.isBlank()) resolvedName = browsed.artistName
                    if (!browsed.avatarUrl.isNullOrBlank()) avatarUrl = browsed.avatarUrl
                    if (!browsed.subscriberText.isNullOrBlank()) subscriberText = browsed.subscriberText
                    browsed.topSongs.forEach { topSongs.putIfAbsent(it.id, it) }
                    browsed.albums.forEach { albums.putIfAbsent(it.browseId, it) }
                    browsed.singles.forEach { singles.putIfAbsent(it.browseId, it) }
                }
            }

            // 3. Respaldo / complemento de álbumes y sencillos mediante búsqueda filtrada
            if (albums.isEmpty()) {
                runCatching {
                    searchReleases(resolvedName, ALBUMS_FILTER_PARAMS, isSingleFallback = false)
                        .forEach { albums.putIfAbsent(it.browseId, it) }
                }
            }
            if (singles.isEmpty()) {
                runCatching {
                    searchReleases(resolvedName, SINGLES_FILTER_PARAMS, isSingleFallback = true)
                        .forEach { singles.putIfAbsent(it.browseId, it) }
                }
            }
            if (topSongs.isEmpty()) {
                runCatching {
                    YouTubeMusicClient.searchSongs(resolvedName, limit = 18)
                        .getOrNull()
                        .orEmpty()
                        .filter { it.artist.contains(cleanArtist, ignoreCase = true) || cleanArtist.contains(it.artist, ignoreCase = true) }
                        .forEach { topSongs.putIfAbsent(it.id, it) }
                }
            }
            if (topSongs.isEmpty()) {
                runCatching {
                    AudiusClient.searchTracks(resolvedName, limit = 12)
                        .getOrNull()
                        .orEmpty()
                        .forEach { topSongs.putIfAbsent(it.id, it) }
                }
            }

            // Agregar coincidencias locales al final si no están ya
            localMatches.forEach { topSongs.putIfAbsent(it.id, it) }
            localAlbums.forEach { summary ->
                if (summary.isSingle) singles.putIfAbsent(summary.browseId, summary)
                else albums.putIfAbsent(summary.browseId, summary)
            }

            if (avatarUrl.isNullOrBlank()) {
                avatarUrl = topSongs.values.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
                    ?: albums.values.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri
            }

            ArtistDiscography(
                artistName = resolvedName,
                browseId = artistBrowseId,
                avatarUrl = avatarUrl,
                subscriberText = subscriberText,
                topSongs = topSongs.values.toList(),
                albums = albums.values.toList(),
                singles = singles.values.toList(),
            )
        }
    }

    suspend fun fetchAlbumForSong(
        song: SongEntity,
        localSongs: List<SongEntity> = emptyList(),
    ): Result<AlbumDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val ytId = YouTubeMusicClient.extractVideoId(song.uri)

            // 1. Si es pista de YouTube Music, intentar obtener el browseId EXACTO del álbum desde /next
            if (ytId != null) {
                val exactAlbumBrowseId = runCatching { resolveAlbumBrowseIdFromTrack(ytId) }.getOrNull()
                if (!exactAlbumBrowseId.isNullOrBlank()) {
                    val browsed = runCatching {
                        browseAlbum(
                            browseId = exactAlbumBrowseId,
                            fallbackTitle = song.album,
                            fallbackArtist = song.artist,
                            fallbackArtwork = song.artworkUri,
                            seedSong = song,
                        )
                    }.getOrNull()
                    if (browsed != null && browsed.tracks.isNotEmpty()) {
                        return@runCatching browsed
                    }
                }

                // 2. Si el nombre del álbum parece un álbum real (no genérico / no sencillo idéntico al título), buscarlo
                if (!isLikelySingleAlbum(song)) {
                    val matchedSummary = runCatching {
                        searchReleases("${song.artist} ${song.album}", ALBUMS_FILTER_PARAMS, isSingleFallback = false)
                            .firstOrNull {
                                it.title.equals(song.album, ignoreCase = true) ||
                                    it.title.contains(song.album, ignoreCase = true) ||
                                    song.album.contains(it.title, ignoreCase = true)
                            }
                    }.getOrNull()
                    if (matchedSummary != null && !matchedSummary.browseId.isBlank()) {
                        val browsed = runCatching {
                            browseAlbum(
                                browseId = matchedSummary.browseId,
                                fallbackTitle = matchedSummary.title,
                                fallbackArtist = matchedSummary.artist,
                                fallbackArtwork = matchedSummary.artworkUri ?: song.artworkUri,
                                seedSong = song,
                            )
                        }.getOrNull()
                        if (browsed != null && browsed.tracks.isNotEmpty()) {
                            return@runCatching browsed
                        }
                    }
                }

                // 3. Si es sencillo o no pertenece a un álbum multi-pista, mostrar solo la canción
                return@runCatching AlbumDetail(
                    title = song.title,
                    artist = song.artist,
                    yearText = "Sencillo",
                    artworkUri = song.artworkUri,
                    isSingle = true,
                    tracks = listOf(song),
                )
            }

            // Canciones locales / Audius: agrupar por álbum y artista
            val albumClean = song.album.trim()
            if (albumClean.lowercase() !in genericAlbumNames) {
                val matchingLocal = localSongs.filter {
                    it.album.equals(albumClean, ignoreCase = true) &&
                        (it.artist.equals(song.artist, ignoreCase = true) ||
                            it.artist.contains(song.artist, ignoreCase = true) ||
                            song.artist.contains(it.artist, ignoreCase = true))
                }.distinctBy { it.id }

                if (matchingLocal.size > 1) {
                    return@runCatching AlbumDetail(
                        title = albumClean,
                        artist = song.artist,
                        yearText = "Álbum • ${matchingLocal.size} pistas",
                        artworkUri = song.artworkUri ?: matchingLocal.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                        isSingle = false,
                        tracks = matchingLocal,
                    )
                }
            }

            // Sencillo local o de stream
            AlbumDetail(
                title = song.title,
                artist = song.artist,
                yearText = "Sencillo",
                artworkUri = song.artworkUri,
                isSingle = true,
                tracks = listOf(song),
            )
        }
    }

    suspend fun fetchAlbumBySummary(
        summary: CatalogAlbumSummary,
        localSongs: List<SongEntity> = emptyList(),
    ): Result<AlbumDetail> = withContext(Dispatchers.IO) {
        runCatching {
            if (summary.browseId.startsWith("local_album:")) {
                val raw = summary.browseId.removePrefix("local_album:")
                val albumTitle = raw.substringBefore("|")
                val artistName = raw.substringAfter("|", summary.artist)
                val tracks = localSongs.filter {
                    it.album.equals(albumTitle, ignoreCase = true) &&
                        it.artist.contains(artistName, ignoreCase = true)
                }
                return@runCatching AlbumDetail(
                    browseId = summary.browseId,
                    title = albumTitle,
                    artist = artistName,
                    yearText = if (tracks.size <= 1) "Sencillo" else "Álbum • ${tracks.size} pistas",
                    artworkUri = summary.artworkUri ?: tracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    isSingle = tracks.size <= 1,
                    tracks = tracks,
                )
            }
            browseAlbum(
                browseId = summary.browseId,
                fallbackTitle = summary.title,
                fallbackArtist = summary.artist,
                fallbackArtwork = summary.artworkUri,
                seedSong = null,
                isSingleHint = summary.isSingle,
            )
        }
    }

    private data class ArtistSearchHit(
        val browseId: String,
        val name: String,
        val avatarUrl: String?,
    )

    private fun searchArtistBrowseInfo(artistName: String): ArtistSearchHit? {
        val payload = JsonObject(
            mapOf(
                "context" to JsonObject(mapOf("client" to buildWebRemixClient())),
                "query" to JsonPrimitive(artistName),
                "params" to JsonPrimitive(ARTISTS_FILTER_PARAMS),
            )
        ).toString()
        val root = json.parseToJsonElement(postJson(SEARCH_URL, payload))
        var hit: ArtistSearchHit? = null

        fun walk(el: JsonElement) {
            if (hit != null) return
            when (el) {
                is JsonObject -> {
                    el["musicResponsiveListItemRenderer"]?.jsonObjectOrNull()?.let { item ->
                        val browseId = item["navigationEndpoint"]?.jsonObjectOrNull()
                            ?.get("browseEndpoint")?.jsonObjectOrNull()
                            ?.stringAt("browseId")
                        if (!browseId.isNullOrBlank() && (browseId.startsWith("UC") || browseId.startsWith("MPLA"))) {
                            val title = item["flexColumns"]?.jsonArrayOrNull()
                                ?.firstOrNull()?.jsonObjectOrNull()
                                ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
                                ?.get("text")?.jsonObjectOrNull()?.runsText().orEmpty()
                            val art = extractBestThumb(item["thumbnail"]?.jsonObjectOrNull())
                            hit = ArtistSearchHit(
                                browseId = browseId,
                                name = title.ifBlank { artistName },
                                avatarUrl = art,
                            )
                            return
                        }
                    }
                    el.values.forEach { walk(it) }
                }
                is JsonArray -> el.forEach { walk(it) }
                else -> Unit
            }
        }
        walk(root)
        return hit
    }

    private fun browseArtist(browseId: String, fallbackName: String): ArtistDiscography {
        val payload = JsonObject(
            mapOf(
                "context" to JsonObject(mapOf("client" to buildWebRemixClient())),
                "browseId" to JsonPrimitive(browseId),
            )
        ).toString()
        val root = json.parseToJsonElement(postJson(BROWSE_URL, payload))

        var artistName = fallbackName
        var avatarUrl: String? = null
        var subscriberText: String? = null
        val topSongs = LinkedHashMap<String, SongEntity>()
        val albums = LinkedHashMap<String, CatalogAlbumSummary>()
        val singles = LinkedHashMap<String, CatalogAlbumSummary>()

        fun extractHeader(obj: JsonObject) {
            val header = obj["musicImmersiveHeaderRenderer"]?.jsonObjectOrNull()
                ?: obj["musicVisualHeaderRenderer"]?.jsonObjectOrNull()
                ?: return
            header["title"]?.jsonObjectOrNull()?.runsText()?.takeIf { it.isNotBlank() }?.let {
                artistName = it
            }
            extractBestThumb(header["thumbnail"]?.jsonObjectOrNull())?.let {
                avatarUrl = it
            }
            header["subscriptionButton"]?.jsonObjectOrNull()
                ?.get("subscribeButtonRenderer")?.jsonObjectOrNull()
                ?.get("subscriberCountText")?.jsonObjectOrNull()?.runsText()
                ?.takeIf { it.isNotBlank() }
                ?.let { subscriberText = "$it suscriptores" }
        }

        fun walk(el: JsonElement) {
            when (el) {
                is JsonObject -> {
                    extractHeader(el)
                    el["musicShelfRenderer"]?.jsonObjectOrNull()?.let { shelf ->
                        val shelfTitle = shelf["title"]?.jsonObjectOrNull()?.runsText()?.lowercase().orEmpty()
                        if (shelfTitle.contains("cancion") || shelfTitle.contains("song") || shelfTitle.contains("popular") || shelfTitle.isBlank()) {
                            shelf["contents"]?.jsonArrayOrNull()?.forEach { row ->
                                row.jsonObjectOrNull()?.get("musicResponsiveListItemRenderer")?.jsonObjectOrNull()?.let { item ->
                                    parseSongRow(item, fallbackArtist = artistName)?.let { song ->
                                        topSongs.putIfAbsent(song.id, song)
                                    }
                                }
                            }
                        }
                    }
                    el["musicCarouselShelfRenderer"]?.jsonObjectOrNull()?.let { shelf ->
                        val shelfTitle = shelf["header"]?.jsonObjectOrNull()
                            ?.get("musicCarouselShelfBasicHeaderRenderer")?.jsonObjectOrNull()
                            ?.get("title")?.jsonObjectOrNull()?.runsText()?.lowercase().orEmpty()
                        val isAlbumsShelf = shelfTitle.contains("álbum") || shelfTitle.contains("album")
                        val isSinglesShelf = shelfTitle.contains("sencillo") || shelfTitle.contains("single") || shelfTitle.contains("ep")
                        if (isAlbumsShelf || isSinglesShelf) {
                            shelf["contents"]?.jsonArrayOrNull()?.forEach { entry ->
                                entry.jsonObjectOrNull()?.get("musicTwoRowItemRenderer")?.jsonObjectOrNull()?.let { card ->
                                    parseAlbumCard(card, fallbackArtist = artistName, defaultIsSingle = isSinglesShelf)?.let { album ->
                                        if (isSinglesShelf || album.isSingle) {
                                            singles.putIfAbsent(album.browseId, album)
                                        } else {
                                            albums.putIfAbsent(album.browseId, album)
                                        }
                                    }
                                }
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

        return ArtistDiscography(
            artistName = artistName,
            browseId = browseId,
            avatarUrl = avatarUrl,
            subscriberText = subscriberText,
            topSongs = topSongs.values.toList(),
            albums = albums.values.toList(),
            singles = singles.values.toList(),
        )
    }

    private fun searchReleases(
        query: String,
        filterParams: String,
        isSingleFallback: Boolean,
    ): List<CatalogAlbumSummary> {
        val payload = JsonObject(
            mapOf(
                "context" to JsonObject(mapOf("client" to buildWebRemixClient())),
                "query" to JsonPrimitive(query),
                "params" to JsonPrimitive(filterParams),
            )
        ).toString()
        val root = json.parseToJsonElement(postJson(SEARCH_URL, payload))
        val results = LinkedHashMap<String, CatalogAlbumSummary>()

        fun walk(el: JsonElement) {
            if (results.size >= 16) return
            when (el) {
                is JsonObject -> {
                    el["musicResponsiveListItemRenderer"]?.jsonObjectOrNull()?.let { item ->
                        val browseId = item["navigationEndpoint"]?.jsonObjectOrNull()
                            ?.get("browseEndpoint")?.jsonObjectOrNull()
                            ?.stringAt("browseId")
                        if (!browseId.isNullOrBlank() && (browseId.startsWith("MPREb_") || browseId.startsWith("OLAK"))) {
                            val flex = item["flexColumns"]?.jsonArrayOrNull().orEmpty()
                            val title = flex.getOrNull(0)?.jsonObjectOrNull()
                                ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
                                ?.get("text")?.jsonObjectOrNull()?.runsText().orEmpty()
                            val subtitleText = flex.getOrNull(1)?.jsonObjectOrNull()
                                ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
                                ?.get("text")?.jsonObjectOrNull()?.runsText().orEmpty()
                            val parts = subtitleText.split("•").map { it.trim() }.filter { it.isNotEmpty() }
                            val lowerSub = subtitleText.lowercase()
                            val isSingle = isSingleFallback || lowerSub.contains("single") || lowerSub.contains("sencillo")
                            val year = parts.firstOrNull { yearRegex.matches(it) }
                            val artistGuess = parts.firstOrNull {
                                !yearRegex.matches(it) && it.lowercase() !in ignoredMetaWords
                            } ?: query
                            val typeLabel = when {
                                isSingle -> "Sencillo"
                                lowerSub.contains("ep") -> "EP"
                                else -> "Álbum"
                            }
                            if (title.isNotBlank()) {
                                results.putIfAbsent(
                                    browseId,
                                    CatalogAlbumSummary(
                                        browseId = browseId,
                                        title = title,
                                        artist = artistGuess,
                                        yearOrType = if (year != null) "$typeLabel • $year" else typeLabel,
                                        artworkUri = extractBestThumb(item["thumbnail"]?.jsonObjectOrNull()),
                                        isSingle = isSingle,
                                    )
                                )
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
        return results.values.toList()
    }

    private fun resolveAlbumBrowseIdFromTrack(videoId: String): String? {
        val payload = JsonObject(
            mapOf(
                "context" to JsonObject(mapOf("client" to buildWebRemixClient())),
                "videoId" to JsonPrimitive(videoId),
                "isAudioOnly" to JsonPrimitive(true),
            )
        ).toString()
        val root = json.parseToJsonElement(postJson(NEXT_URL, payload))
        var albumBrowseId: String? = null

        fun inspectRuns(runs: JsonArray?) {
            runs?.forEach { r ->
                val browseEndpoint = r.jsonObjectOrNull()
                    ?.get("navigationEndpoint")?.jsonObjectOrNull()
                    ?.get("browseEndpoint")?.jsonObjectOrNull()
                val bid = browseEndpoint?.stringAt("browseId")
                if (!bid.isNullOrBlank() && bid.startsWith("MPREb_")) {
                    albumBrowseId = bid
                    return
                }
            }
        }

        fun walk(el: JsonElement) {
            if (albumBrowseId != null) return
            when (el) {
                is JsonObject -> {
                    el["playlistPanelVideoRenderer"]?.jsonObjectOrNull()?.let { vr ->
                        val vid = vr.stringAt("videoId")
                        if (vid == videoId) {
                            inspectRuns(vr["longBylineText"]?.jsonObjectOrNull()?.get("runs")?.jsonArrayOrNull())
                            if (albumBrowseId == null) {
                                inspectRuns(vr["shortBylineText"]?.jsonObjectOrNull()?.get("runs")?.jsonArrayOrNull())
                            }
                            if (albumBrowseId != null) return
                        }
                    }
                    el.values.forEach { walk(it) }
                }
                is JsonArray -> el.forEach { walk(it) }
                else -> Unit
            }
        }
        walk(root)
        return albumBrowseId
    }

    private fun browseAlbum(
        browseId: String,
        fallbackTitle: String,
        fallbackArtist: String,
        fallbackArtwork: String?,
        seedSong: SongEntity?,
        isSingleHint: Boolean = false,
    ): AlbumDetail {
        val payload = JsonObject(
            mapOf(
                "context" to JsonObject(mapOf("client" to buildWebRemixClient())),
                "browseId" to JsonPrimitive(browseId),
            )
        ).toString()
        val root = json.parseToJsonElement(postJson(BROWSE_URL, payload))

        var title = fallbackTitle
        var artist = fallbackArtist
        var artwork = fallbackArtwork
        var yearText: String? = null
        var headerSaysSingle = isSingleHint
        val tracks = LinkedHashMap<String, SongEntity>()

        fun extractHeader(obj: JsonObject) {
            obj["musicResponsiveHeaderRenderer"]?.jsonObjectOrNull()?.let { h ->
                h["title"]?.jsonObjectOrNull()?.runsText()?.takeIf { it.isNotBlank() }?.let { title = it }
                val sub = h["subtitle"]?.jsonObjectOrNull()?.runsText().orEmpty()
                if (sub.isNotBlank()) {
                    val lower = sub.lowercase()
                    if (lower.contains("single") || lower.contains("sencillo")) headerSaysSingle = true
                    yearText = sub
                }
                h["straplineTextOne"]?.jsonObjectOrNull()?.runsText()?.takeIf { it.isNotBlank() }?.let { artist = it }
                extractBestThumb(h["thumbnail"]?.jsonObjectOrNull())?.let { artwork = it }
            }
            obj["musicDetailHeaderRenderer"]?.jsonObjectOrNull()?.let { h ->
                h["title"]?.jsonObjectOrNull()?.runsText()?.takeIf { it.isNotBlank() }?.let { title = it }
                val sub = h["subtitle"]?.jsonObjectOrNull()?.runsText().orEmpty()
                if (sub.isNotBlank()) {
                    val lower = sub.lowercase()
                    if (lower.contains("single") || lower.contains("sencillo")) headerSaysSingle = true
                    val parts = sub.split("•").map { it.trim() }.filter { it.isNotEmpty() }
                    yearText = parts.firstOrNull { yearRegex.matches(it) } ?: sub
                    parts.firstOrNull {
                        !yearRegex.matches(it) && it.lowercase() !in ignoredMetaWords
                    }?.let { artist = it }
                }
                extractBestThumb(h["thumbnail"]?.jsonObjectOrNull())?.let { artwork = it }
            }
        }

        fun walk(el: JsonElement) {
            when (el) {
                is JsonObject -> {
                    extractHeader(el)
                    el["musicResponsiveListItemRenderer"]?.jsonObjectOrNull()?.let { item ->
                        parseSongRow(
                            item = item,
                            fallbackArtist = artist,
                            overrideAlbum = title,
                            overrideArtwork = artwork,
                        )?.let { song ->
                            tracks.putIfAbsent(song.id, song)
                        }
                    }
                    el.values.forEach { walk(it) }
                }
                is JsonArray -> el.forEach { walk(it) }
                else -> Unit
            }
        }
        walk(root)

        val resolvedTracks = tracks.values.toList()
        val isSingle = headerSaysSingle || resolvedTracks.size <= 1
        val finalTracks = when {
            isSingle && seedSong != null -> listOf(
                resolvedTracks.firstOrNull { it.id == seedSong.id }
                    ?: seedSong.copy(
                        album = title.ifBlank { seedSong.title },
                        artworkUri = seedSong.artworkUri ?: artwork,
                    )
            )
            isSingle && resolvedTracks.isNotEmpty() -> listOf(resolvedTracks.first())
            resolvedTracks.isNotEmpty() -> resolvedTracks
            seedSong != null -> listOf(seedSong)
            else -> emptyList()
        }

        return AlbumDetail(
            browseId = browseId,
            title = title.ifBlank { seedSong?.title ?: "Álbum" },
            artist = artist.ifBlank { seedSong?.artist ?: "Artista" },
            yearText = if (isSingle) "Sencillo" else yearText,
            artworkUri = artwork,
            isSingle = isSingle,
            tracks = finalTracks,
        )
    }

    private fun parseAlbumCard(
        card: JsonObject,
        fallbackArtist: String,
        defaultIsSingle: Boolean,
    ): CatalogAlbumSummary? {
        val browseId = card["navigationEndpoint"]?.jsonObjectOrNull()
            ?.get("browseEndpoint")?.jsonObjectOrNull()
            ?.stringAt("browseId")
            ?: return null
        if (!browseId.startsWith("MPREb_") && !browseId.startsWith("OLAK")) return null

        val title = card["title"]?.jsonObjectOrNull()?.runsText().orEmpty()
        if (title.isBlank()) return null

        val subText = card["subtitle"]?.jsonObjectOrNull()?.runsText().orEmpty()
        val lower = subText.lowercase()
        val isSingle = defaultIsSingle || lower.contains("single") || lower.contains("sencillo")
        val art = extractBestThumb(card["thumbnailRenderer"]?.jsonObjectOrNull())

        return CatalogAlbumSummary(
            browseId = browseId,
            title = title,
            artist = fallbackArtist,
            yearOrType = subText.ifBlank { if (isSingle) "Sencillo" else "Álbum" },
            artworkUri = art,
            isSingle = isSingle,
        )
    }

    private fun parseSongRow(
        item: JsonObject,
        fallbackArtist: String,
        overrideAlbum: String? = null,
        overrideArtwork: String? = null,
    ): SongEntity? {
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

        val subRuns = flex.getOrNull(1)?.jsonObjectOrNull()
            ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObjectOrNull()
            ?.get("text")?.jsonObjectOrNull()?.runsList().orEmpty()
        val fixedRuns = item["fixedColumns"]?.jsonArrayOrNull()
            ?.firstOrNull()?.jsonObjectOrNull()
            ?.get("musicResponsiveListItemFixedColumnRenderer")?.jsonObjectOrNull()
            ?.get("text")?.jsonObjectOrNull()?.runsList().orEmpty()

        val allParts = (subRuns + if (fixedRuns.isNotEmpty()) listOf("•") + fixedRuns else emptyList())
            .joinToString("")
            .split("•")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        var durationMs = 0L
        val meaningful = mutableListOf<String>()
        for (p in allParts) {
            val lower = p.lowercase()
            when {
                durationRegex.matches(p) -> durationMs = parseDurationMs(p)
                lower in ignoredMetaWords || yearRegex.matches(p) -> Unit
                lower.contains("vistas") || lower.contains("views") || lower.contains("reproducciones") -> Unit
                else -> meaningful.add(p)
            }
        }
        val artist = meaningful.firstOrNull()?.ifBlank { null } ?: fallbackArtist
        val album = overrideAlbum?.takeIf { it.isNotBlank() }
            ?: meaningful.getOrNull(1)?.ifBlank { null }
            ?: title
        val art = extractBestThumb(item["thumbnail"]?.jsonObjectOrNull()) ?: overrideArtwork

        val accent = aquaPalette[abs(videoId.hashCode()) % aquaPalette.size]
        return SongEntity(
            id = "yt_$videoId",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs.coerceAtLeast(0L),
            uri = "${YouTubeMusicClient.URI_SCHEME}$videoId",
            artworkUri = art,
            genre = "YouTube Music",
            formatLabel = "YT",
            sampleRateHz = 44100,
            bitrateKbps = 0,
            isBuiltInSample = false,
            accentHex = accent,
        )
    }

    private fun buildWebRemixClient(): JsonObject = JsonObject(
        mapOf(
            "clientName" to JsonPrimitive("WEB_REMIX"),
            "clientVersion" to JsonPrimitive("1.20250317.01.00"),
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

    private fun extractBestThumb(thumbContainer: JsonObject?): String? {
        val thumbObj = thumbContainer
            ?.get("musicThumbnailRenderer")?.jsonObjectOrNull()
            ?.get("thumbnail")?.jsonObjectOrNull()
            ?: thumbContainer?.get("croppedSquareThumbnailRenderer")?.jsonObjectOrNull()
                ?.get("thumbnail")?.jsonObjectOrNull()
            ?: thumbContainer?.get("thumbnail")?.jsonObjectOrNull()
            ?: thumbContainer
        val list = thumbObj?.get("thumbnails")?.jsonArrayOrNull() ?: return null
        val url = list.mapNotNull { it.jsonObjectOrNull()?.stringAt("url") }.lastOrNull() ?: return null
        return if (url.contains("googleusercontent.com") && googleThumbSizeRegex.containsMatchIn(url)) {
            url.replace(googleThumbSizeRegex, "=w544-h544-l90-rj")
        } else {
            url
        }
    }

    private fun postJson(url: String, payload: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 9000
            readTimeout = 13000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", "es-419,es;q=0.9,en;q=0.5")
            setRequestProperty("Connection", "keep-alive")
            setRequestProperty("User-Agent", WEB_USER_AGENT)
            setRequestProperty("Origin", "https://music.youtube.com")
            setRequestProperty("Referer", "https://music.youtube.com/")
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
}
