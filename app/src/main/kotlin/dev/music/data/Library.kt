package dev.music.data

import android.content.ContentResolver
import android.content.Context
import android.content.ContentUris
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNo: Int,
) {
    val uri: Uri get() = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

    fun toJson() = JSONObject().put("i", id).put("t", title).put("a", artist).put("l", album)
        .put("b", albumId).put("d", durationMs).put("n", trackNo)

    companion object {
        fun fromJson(o: JSONObject) = Track(o.getLong("i"), o.getString("t"), o.getString("a"), o.getString("l"), o.getLong("b"), o.getLong("d"), o.getInt("n"))
    }
}

data class Album(val id: Long, val name: String, val artist: String, val tracks: List<Track>)

data class Artist(val name: String, val albums: Int, val tracks: List<Track>)

fun List<Track>.albums(): List<Album> =
    groupBy { it.albumId }.map { (id, ts) ->
        val sorted = ts.sortedBy { it.trackNo }
        val artists = sorted.map { it.artist }.distinct()
        Album(id, sorted.first().album, if (artists.size == 1) artists.first() else "Various artists", sorted)
    }.sortedBy { it.name.lowercase() }

fun List<Track>.artists(): List<Artist> =
    groupBy { it.artist }.map { (name, ts) -> Artist(name, ts.map { it.albumId }.distinct().size, ts) }
        .sortedBy { it.name.lowercase() }

object Library {
    private val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

    /** Reads every music file MediaStore knows about; call off the main thread. */
    fun load(resolver: ContentResolver): List<Track> {
        val cols = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
        )
        val out = mutableListOf<Track>()
        resolver.query(collection, cols, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, null)?.use { c ->
            while (c.moveToNext()) {
                out += Track(
                    id = c.getLong(0),
                    title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "Unknown title",
                    artist = c.getString(2)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown artist",
                    album = c.getString(3)?.takeIf { it.isNotBlank() } ?: "Unknown album",
                    albumId = c.getLong(4),
                    durationMs = c.getLong(5),
                    trackNo = c.getInt(6) % 1000,
                )
            }
        }
        return out.sortedWith(compareBy({ it.artist.lowercase() }, { it.album.lowercase() }, { it.trackNo }, { it.title.lowercase() }))
            .also(::index)
    }

    private val albumOf = ConcurrentHashMap<Long, Long>()

    private fun index(tracks: List<Track>) = tracks.forEach { albumOf[it.id] = it.albumId }

    private fun file(context: Context) = File(context.cacheDir, "library.json")

    /** The library as of the last scan, so the UI has something to show before MediaStore answers. */
    fun loadCached(context: Context): List<Track> = runCatching {
        val arr = JSONArray(file(context).readText())
        List(arr.length()) { Track.fromJson(arr.getJSONObject(it)) }.also(::index)
    }.getOrDefault(emptyList())

    fun saveCache(context: Context, tracks: List<Track>) {
        runCatching {
            val arr = JSONArray()
            tracks.forEach { arr.put(it.toJson()) }
            val tmp = File(context.cacheDir, "library.json.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(file(context))
        }
    }

    // Sized by bytes (an eighth of the heap) and keyed by album and size, so every track of an album shares one decode.
    private val cache = object : LruCache<Long, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: Long, value: Bitmap) = value.byteCount
    }

    private fun key(trackId: Long, px: Int) = (albumOf[trackId] ?: -trackId) * 4096 + px

    fun cachedArt(trackId: Long, px: Int): Bitmap? = cache.get(key(trackId, px))

    /** Embedded or folder artwork for a track, or null if there is none; call off the main thread. */
    fun art(resolver: ContentResolver, trackId: Long, px: Int): Bitmap? {
        cachedArt(trackId, px)?.let { return it }
        val uri = ContentUris.withAppendedId(collection, trackId)
        return runCatching { resolver.loadThumbnail(uri, Size(px, px), null) }.getOrNull()?.also { cache.put(key(trackId, px), it) }
    }
}

fun fmtTime(ms: Long): String {
    val s = ms / 1000
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
