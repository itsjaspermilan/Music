package dev.music.playback

import android.content.Context
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import dev.music.data.Track
import org.json.JSONArray
import org.json.JSONObject

private const val ALBUM_ID = "dev.music.ALBUM_ID"

fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id.toString())
    .setUri(uri)
    .setMediaMetadata(
        MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album).setAlbumArtist(artist)
            .setTrackNumber(trackNo.takeIf { it > 0 }).setIsBrowsable(false).setIsPlayable(true)
            .setExtras(Bundle().apply { putLong(ALBUM_ID, albumId) })
            .setArtworkUri(ArtProvider.uri(this))
            .build(),
    )
    .build()

/** Remembers the queue and position so the last song is still there after the app is swiped away. */
class QueueStore(context: Context) {
    private val prefs = context.getSharedPreferences("queue", Context.MODE_PRIVATE)

    fun save(player: Player) {
        val tracks = JSONArray()
        for (i in 0 until player.mediaItemCount) {
            val item = player.getMediaItemAt(i)
            val md = item.mediaMetadata
            val id = item.mediaId.toLongOrNull() ?: continue
            tracks.put(
                JSONObject().put("i", id).put("t", md.title?.toString().orEmpty()).put("a", md.artist?.toString().orEmpty())
                    .put("l", md.albumTitle?.toString().orEmpty()).put("n", md.trackNumber ?: 0)
                    .put("b", md.extras?.getLong(ALBUM_ID) ?: 0L),
            )
        }
        if (tracks.length() == 0) return
        prefs.edit()
            .putString("items", tracks.toString())
            .putInt("index", player.currentMediaItemIndex)
            .putLong("position", player.currentPosition)
            .putBoolean("shuffle", player.shuffleModeEnabled)
            .putInt("repeat", player.repeatMode)
            .apply()
    }

    /** Puts the saved queue back into [player], paused. */
    fun restore(player: Player) {
        val json = prefs.getString("items", null) ?: return
        val items = runCatching {
            val arr = JSONArray(json)
            List(arr.length()) {
                val o = arr.getJSONObject(it)
                Track(o.getLong("i"), o.getString("t"), o.getString("a"), o.getString("l"), o.optLong("b"), 0, o.getInt("n")).toMediaItem()
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return
        player.shuffleModeEnabled = prefs.getBoolean("shuffle", false)
        player.repeatMode = prefs.getInt("repeat", Player.REPEAT_MODE_OFF)
        player.setMediaItems(items, prefs.getInt("index", 0).coerceIn(items.indices), prefs.getLong("position", 0L))
        player.prepare()
    }
}
