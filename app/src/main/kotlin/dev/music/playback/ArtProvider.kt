package dev.music.playback

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import dev.music.data.Library
import dev.music.data.Track
import java.io.File
import java.io.FileNotFoundException

/**
 * Serves cover art as JPEG files to other apps' media browsers (Android Auto, the system media controls).
 * They load artwork URIs in their own process and can neither read our audio files nor decode a cover out of them.
 * Not exported: [PlaybackService] grants read access to each controller that connects.
 */
class ArtProvider : ContentProvider() {
    override fun onCreate() = true

    override fun getType(uri: Uri) = "image/jpeg"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val (album, track) = uri.pathSegments.takeIf { it.size == 3 && it[0] == "album" }?.let { it[1] to it[2].toLongOrNull() }
            ?: throw FileNotFoundException(uri.toString())
        if (track == null) throw FileNotFoundException(uri.toString())
        val context = requireNotNull(context)
        val file = File(context.cacheDir, "art/$album.jpg")
        synchronized(this) {
            if (!file.exists()) {
                val art = Library.art(context.contentResolver, track, SIZE) ?: throw FileNotFoundException("no artwork for $uri")
                file.parentFile?.mkdirs()
                val tmp = File(file.path + ".tmp")
                tmp.outputStream().use { art.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                tmp.renameTo(file)
            }
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0

    companion object {
        private const val SIZE = 512
        val ROOT: Uri = Uri.parse("content://dev.music.art/")

        /** Cover art for [track], cached per album; tracks without a known album get their own file. */
        fun uri(track: Track): Uri = ROOT.buildUpon().appendPath("album")
            .appendPath(if (track.albumId > 0) track.albumId.toString() else "t${track.id}")
            .appendPath(track.id.toString()).build()
    }
}
