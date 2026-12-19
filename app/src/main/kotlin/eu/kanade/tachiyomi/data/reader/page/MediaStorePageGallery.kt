package eu.kanade.tachiyomi.data.reader.page

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import java.io.IOException

/**
 * Saves pages through MediaStore, which needs no storage permission on Android 10 and later. The entry stays pending
 * until the bytes are written, so the gallery never shows a half-written page, and a failed write removes it.
 */
internal class MediaStorePageGallery(
    private val resolver: ContentResolver,
) : PageGallery {
    override fun save(
        file: PageFile,
        folder: String,
    ): Boolean {
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Images.Media.MIME_TYPE, file.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, folder)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        val isWritten = write(uri = uri, bytes = file.bytes)

        if (isWritten) {
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } else {
            resolver.delete(uri, null, null)
        }

        return isWritten
    }

    private fun write(
        uri: Uri,
        bytes: ByteArray,
    ): Boolean =
        try {
            resolver.openOutputStream(uri)?.use { output -> output.write(bytes) } != null
        } catch (error: IOException) {
            Log.w(TAG, "Cannot save the page", error)
            false
        }

    private companion object {
        const val TAG = "PageGallery"
    }
}
