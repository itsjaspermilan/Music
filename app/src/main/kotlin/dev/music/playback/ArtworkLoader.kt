package dev.music.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Size
import androidx.media3.common.util.BitmapLoader
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.Executors

/**
 * Supplies cover art for the media session (car displays, lock screen, notification).
 * Artwork URIs point at the audio file itself; the cover is read from its tags or folder.
 */
class ArtworkLoader(private val context: Context) : BitmapLoader {
    private val executor = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    override fun supportsMimeType(mimeType: String) = mimeType.startsWith("image/")

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        executor.submit<Bitmap> { requireNotNull(BitmapFactory.decodeByteArray(data, 0, data.size)) { "undecodable artwork" } }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = executor.submit<Bitmap> {
        context.contentResolver.loadThumbnail(uri, Size(512, 512), null)
    }
}
