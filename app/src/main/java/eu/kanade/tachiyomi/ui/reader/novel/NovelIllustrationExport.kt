package eu.kanade.tachiyomi.ui.reader.novel

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import eu.kanade.tachiyomi.util.storage.getUriCompat
import java.io.File
import java.io.OutputStream
import java.util.UUID

internal object NovelIllustrationExport {
    private fun writeImage(
        bitmap: Bitmap,
        output: OutputStream,
    ) {
        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
    }

    fun share(
        context: Context,
        bitmap: Bitmap,
    ): Uri {
        val folder = File(context.cacheDir, "novel_illustrations").apply { mkdirs() }
        val expiry = System.currentTimeMillis() - 86_400_000
        folder.listFiles()?.filter { it.lastModified() < expiry }?.forEach(File::delete)
        val file = File.createTempFile("illustration-", ".png", folder)
        try {
            file.outputStream().use { writeImage(bitmap, it) }
            return file.getUriCompat(context)
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    fun save(
        context: Context,
        bitmap: Bitmap,
    ) {
        val name = "Illustration-${UUID.randomUUID().toString().take(8)}.png"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val file = File(directory, name)
            try {
                file.outputStream().use { writeImage(bitmap, it) }
                MediaScannerConnection.scanFile(context, arrayOf(file.path), arrayOf("image/png"), null)
            } catch (error: Exception) {
                file.delete()
                throw error
            }
            return
        }

        val resolver = context.contentResolver
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { writeImage(bitmap, it) }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) == 1)
        } catch (error: Exception) {
            resolver.delete(uri, null, null)
            throw error
        }
    }
}
