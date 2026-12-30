package com.kalin.music.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class SongBookmark(
    val id: String,
    val songId: String,
    val positionMs: Long,
    val label: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Almacén persistente de marcadores por canción usando SharedPreferences + JSON
 * (sin modificar el esquema ni la versión de la base de datos Room).
 */
class SongBookmarksStore(context: Context) {

    private val prefs = context.getSharedPreferences("kalin_bookmarks", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _bookmarks = MutableStateFlow(loadFromDisk())
    val bookmarks: StateFlow<List<SongBookmark>> = _bookmarks.asStateFlow()

    fun add(songId: String, positionMs: Long, label: String): SongBookmark {
        val cleanLabel = label.trim().ifBlank { "Momento guardado" }.take(60)
        val entry = SongBookmark(
            id = "bm_${UUID.randomUUID().toString().take(8)}",
            songId = songId,
            positionMs = positionMs.coerceAtLeast(0L),
            label = cleanLabel,
        )
        val next = (_bookmarks.value + entry).sortedBy { it.positionMs }
        persist(next)
        return entry
    }

    fun remove(bookmarkId: String) {
        val next = _bookmarks.value.filterNot { it.id == bookmarkId }
        persist(next)
    }

    fun exportAll(): List<SongBookmark> = _bookmarks.value

    fun importMerge(incoming: List<SongBookmark>): Int {
        if (incoming.isEmpty()) return 0
        val currentMap = _bookmarks.value.associateBy { it.id }.toMutableMap()
        var added = 0
        incoming.forEach { item ->
            if (!currentMap.containsKey(item.id) && item.songId.isNotBlank()) {
                currentMap[item.id] = item
                added++
            }
        }
        if (added > 0) {
            persist(currentMap.values.sortedBy { it.positionMs })
        }
        return added
    }

    private fun loadFromDisk(): List<SongBookmark> {
        val raw = prefs.getString(KEY_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<SongBookmark>>(raw) }.getOrDefault(emptyList())
    }

    private fun persist(items: List<SongBookmark>) {
        _bookmarks.value = items
        prefs.edit().putString(KEY_JSON, json.encodeToString(items)).apply()
    }

    companion object {
        private const val KEY_JSON = "bookmarks_json"
    }
}
