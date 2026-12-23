package dev.music.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.Executors

/**
 * Supplies cover art for the media session (car displays, lock screen, notification).
 * Artwork URIs point at [ArtProvider].
 */
class ArtworkLoader(private val context: Context) : BitmapLoader {
    private val executor = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    override fun supportsMimeType(mimeType: String) = mimeType.startsWith("image/")

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        executor.submit<Bitmap> { requireNotNull(BitmapFactory.decodeByteArray(data, 0, data.size)) { "undecodable artwork" } }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = executor.submit<Bitmap> {
        requireNotNull(context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)) { "no artwork" }
    }
}
