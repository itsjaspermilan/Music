package dev.music.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import dev.music.data.Library
import dev.music.data.Track
import dev.music.data.albums
import dev.music.data.artists
import java.util.concurrent.Executors
import dev.music.MainActivity
import dev.music.R

/** Keeps playback alive in the background and shows the media notification and lock-screen controls. */
class PlaybackService : MediaLibraryService() {
    private var session: MediaLibrarySession? = null
    private var store: QueueStore? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        val queue = QueueStore(this)
        store = queue
        if (player.mediaItemCount == 0) queue.restore(player)
        player.addListener(object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_TIMELINE_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED, Player.EVENT_REPEAT_MODE_CHANGED)) queue.save(p)
            }
        })
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaLibrarySession.Builder(this, player, BrowseCallback()).setSessionActivity(open).setBitmapLoader(ArtworkLoader(this)).build()
        setMediaNotificationProvider(DefaultMediaNotificationProvider.Builder(this).build().apply { setSmallIcon(R.drawable.ic_notification) })
        // The system media controls read the artwork URI from the platform session without connecting as a controller.
        grantArt(SYSTEM_UI)
    }

    private fun grantArt(pkg: String) {
        if (pkg != packageName) runCatching {
            grantUriPermission(pkg, ArtProvider.ROOT, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
        }
    }

    private companion object {
        const val SYSTEM_UI = "com.android.systemui"
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    private val io = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    private fun tracks(): List<Track> = Library.load(contentResolver)

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p != null) store?.save(p)
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.run { store?.save(player); player.release(); release() }
        session = null
        super.onDestroy()
    }

    private fun folder(id: String, title: String, subtitle: String? = null, art: Track? = null, type: Int = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED) = MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setSubtitle(subtitle).setIsBrowsable(true).setIsPlayable(false)
                .setMediaType(type).setArtworkUri(art?.let(ArtProvider::uri)).build(),
        ).build()

    /** Browse tree for Android Auto and other controllers: Albums, Artists and Songs. */
    private inner class BrowseCallback : MediaLibrarySession.Callback {
        // Controllers such as Android Auto load cover art from ArtProvider in their own process.
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            grantArt(controller.packageName)
            return super.onConnect(session, controller)
        }

        override fun onGetLibraryRoot(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, params: LibraryParams?): ListenableFuture<LibraryResult<MediaItem>> =
            Futures.immediateFuture(LibraryResult.ofItem(folder("root", "Music"), params))

        override fun onGetChildren(
            session: MediaLibrarySession, browser: MediaSession.ControllerInfo, parentId: String, page: Int, pageSize: Int, params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = io.submit<LibraryResult<ImmutableList<MediaItem>>> {
            val items: List<MediaItem> = when {
                parentId == "root" -> listOf(
                    folder("albums", "Albums", type = MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS),
                    folder("artists", "Artists", type = MediaMetadata.MEDIA_TYPE_FOLDER_ARTISTS),
                    folder("songs", "Songs", type = MediaMetadata.MEDIA_TYPE_PLAYLIST),
                )
                parentId == "albums" -> tracks().albums().map { folder("album:${it.id}", it.name, it.artist, it.tracks.first(), MediaMetadata.MEDIA_TYPE_ALBUM) }
                parentId == "artists" -> tracks().artists().map { folder("artist:${it.name}", it.name, "${it.albums} albums", it.tracks.first(), MediaMetadata.MEDIA_TYPE_ARTIST) }
                parentId == "songs" -> tracks().map(Track::toMediaItem)
                parentId.startsWith("album:") -> tracks().albums().firstOrNull { "album:${it.id}" == parentId }?.tracks.orEmpty().map(Track::toMediaItem)
                parentId.startsWith("artist:") -> tracks().filter { "artist:${it.artist}" == parentId }.map(Track::toMediaItem)
                else -> return@submit LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
            }
            val from = (page * pageSize).coerceAtMost(items.size)
            LibraryResult.ofItemList(ImmutableList.copyOf(items.subList(from, (from + pageSize).coerceAtMost(items.size))), params)
        }

        override fun onGetItem(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, mediaId: String): ListenableFuture<LibraryResult<MediaItem>> =
            io.submit<LibraryResult<MediaItem>> {
                val t = mediaId.toLongOrNull()?.let { id -> tracks().firstOrNull { it.id == id } }
                if (t != null) LibraryResult.ofItem(t.toMediaItem(), null) else LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
            }

        // Controllers such as Android Auto send bare media ids (and voice searches); fill in playable items.
        override fun onAddMediaItems(session: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: List<MediaItem>): ListenableFuture<List<MediaItem>> =
            io.submit<List<MediaItem>> {
                val all by lazy { tracks() }
                mediaItems.flatMap { item ->
                    val id = item.mediaId
                    when {
                        item.localConfiguration != null -> listOf(item)
                        id.startsWith("album:") -> all.albums().firstOrNull { "album:${it.id}" == id }?.tracks.orEmpty().map(Track::toMediaItem)
                        id.startsWith("artist:") -> all.filter { "artist:${it.artist}" == id }.map(Track::toMediaItem)
                        id == "songs" -> all.map(Track::toMediaItem)
                        else -> listOfNotNull(id.toLongOrNull()?.let { n -> all.firstOrNull { it.id == n }?.toMediaItem() })
                    }
                }
            }
    }
}
