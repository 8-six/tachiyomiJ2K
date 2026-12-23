package eu.kanade.tachiyomi.feature.manga.overlays

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

private const val JPEG_QUALITY = 95
private const val SHARE_FOLDER = "shared_image"
private const val PROVIDER_SUFFIX = "files"
private const val MAX_NAME = 120

/** J2K's full cover actions: save to Pictures/<app>/covers and share through the app's FileProvider. */
@Suppress("InjectDispatcher", "LabeledExpression") // A one-off export from the cover dialog, outside the view model.
internal object EntryCoverExport {
    suspend fun save(
        context: Context,
        model: Any,
        title: String,
    ): Boolean {
        val bytes = bytes(context, model) ?: return false

        return withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val appName = context.applicationInfo.loadLabel(context.packageManager).toString()
            val values =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "${fileName(title)}.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$appName/covers")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            val isWritten =
                try {
                    resolver.openOutputStream(uri)?.use { output -> output.write(bytes) } != null
                } catch (_: IOException) {
                    false
                }

            if (isWritten) {
                resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            } else {
                resolver.delete(uri, null, null)
            }

            isWritten
        }
    }

    suspend fun share(
        context: Context,
        model: Any,
        title: String,
    ): Boolean {
        val uri = cached(context = context, model = model, title = title) ?: return false
        val send =
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

        return true
    }

    /** The cover as a file other apps can read, for the share sheet and the clipboard; null when it can't be read. */
    suspend fun cached(
        context: Context,
        model: Any,
        title: String,
    ): Uri? {
        val bytes = bytes(context, model) ?: return null
        val file =
            withContext(Dispatchers.IO) {
                try {
                    val folder = File(context.cacheDir, SHARE_FOLDER).apply { mkdirs() }

                    File(folder, "${fileName(title)}.jpg").apply { writeBytes(bytes) }
                } catch (_: IOException) {
                    null
                }
            }

        return file?.let { written ->
            FileProvider.getUriForFile(context, "${context.packageName}.$PROVIDER_SUFFIX", written)
        }
    }

    private suspend fun bytes(
        context: Context,
        model: Any,
    ): ByteArray? {
        val request =
            ImageRequest
                .Builder(context)
                .data(model)
                .allowHardware(false)
                .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return null

        return withContext(Dispatchers.Default) {
            ByteArrayOutputStream()
                .also { output -> result.image.toBitmap().compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output) }
                .toByteArray()
        }
    }

    private fun fileName(title: String): String =
        title
            .replace(Regex("[^\\p{L}\\p{N} ._-]"), "_")
            .trim()
            .take(MAX_NAME)
            .ifEmpty { "cover" }
}
