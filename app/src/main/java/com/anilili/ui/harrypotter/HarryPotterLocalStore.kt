package com.anilili.ui.harrypotter

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class LinkedLocalFile(
    val filmId: String,
    val uri: String,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
) {
    val sizeLabel: String
        get() {
            val gb = sizeBytes / (1024.0 * 1024.0 * 1024.0)
            return if (gb >= 1.0) String.format("%.1f GB", gb)
            else String.format("%.0f MB", sizeBytes / (1024.0 * 1024.0))
        }
    val durationLabel: String
        get() {
            if (durationMs <= 0) return ""
            val totalMin = (durationMs / 60000L).toInt()
            val h = totalMin / 60
            val m = totalMin % 60
            return if (h > 0) "${h}h ${m}m" else "${m}m"
        }
}

/**
 * Remembers which local video the viewer attached to each Harry Potter film.
 */
object HarryPotterLocalStore {
    private const val PREFS = "harry_potter_local"
    private const val KEY = "links_json"

    private val _links = MutableStateFlow<Map<String, LinkedLocalFile>>(emptyMap())
    val links = _links.asStateFlow()

    fun load(context: Context) {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (raw.isNullOrBlank()) {
            _links.value = emptyMap()
            return
        }
        runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, LinkedLocalFile>()
            obj.keys().forEach { id ->
                val o = obj.getJSONObject(id)
                map[id] = LinkedLocalFile(
                    filmId = id,
                    uri = o.getString("uri"),
                    displayName = o.optString("name", "Video"),
                    sizeBytes = o.optLong("size", 0L),
                    durationMs = o.optLong("duration", 0L),
                )
            }
            _links.value = map
        }
    }

    suspend fun link(context: Context, filmId: String, uri: Uri): LinkedLocalFile = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        runCatching {
            resolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        var name = "Video"
        var size = 0L
        resolver.query(uri, null, null, null, null)?.use { c ->
            val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst()) {
                if (nameIdx >= 0) name = c.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = c.getLong(sizeIdx)
            }
        }
        var duration = 0L
        runCatching {
            MediaMetadataRetriever().use { r ->
                r.setDataSource(context, uri)
                duration = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            }
        }
        val linked = LinkedLocalFile(filmId, uri.toString(), name, size, duration)
        val next = _links.value.toMutableMap().apply { put(filmId, linked) }
        persist(context, next)
        _links.value = next
        linked
    }

    fun unlink(context: Context, filmId: String) {
        val next = _links.value.toMutableMap().apply { remove(filmId) }
        persist(context, next)
        _links.value = next
    }

    private fun persist(context: Context, map: Map<String, LinkedLocalFile>) {
        val obj = JSONObject()
        map.forEach { (id, f) ->
            obj.put(
                id,
                JSONObject()
                    .put("uri", f.uri)
                    .put("name", f.displayName)
                    .put("size", f.sizeBytes)
                    .put("duration", f.durationMs),
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, obj.toString())
            .apply()
    }
}
