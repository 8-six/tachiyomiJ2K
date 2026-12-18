package eu.kanade.tachiyomi.feature.reader.shared.lut

import android.app.Application
import android.graphics.Bitmap
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Keeps the LUT as J2K does, in `files/reader_lut.cube`, so it keeps working when the chosen document moves or its
 * permission ends.
 */
@Inject
@ContributesBinding(AppScope::class)
class ReaderLutStore(
    private val application: Application,
) : ReaderLutFiles {
    private val file: File
        get() = File(application.filesDir, FILE_NAME)

    override fun load(): ReaderLut? {
        val bytes =
            try {
                file.takeIf(File::isFile)?.run { inputStream().use { stream -> stream.readUpToOneMoreThan(MAX_BYTES) } }
            } catch (error: IOException) {
                Log.w(TAG, "Could not read the saved reader LUT", error)
                null
            }

        return when (val result = bytes?.let(::parse)) {
            is CubeLutResult.Parsed -> {
                result.lut.toReaderLut()
            }

            is CubeLutResult.Invalid -> {
                Log.w(TAG, "The saved reader LUT is not usable: ${result.problem}")
                null
            }

            null -> {
                null
            }
        }
    }

    override fun import(uri: String): ReaderLutImport {
        val bytes = readDocument(uri)

        return when (val result = bytes?.let(::parse)) {
            null -> ReaderLutImport.Invalid(CubeLutProblem.UNREADABLE)
            is CubeLutResult.Invalid -> ReaderLutImport.Invalid(result.problem)
            is CubeLutResult.Parsed -> save(bytes = bytes, name = displayName(uri), lut = result.lut)
        }
    }

    private fun parse(bytes: ByteArray): CubeLutResult =
        if (bytes.size > MAX_BYTES) {
            CubeLutResult.Invalid(CubeLutProblem.TOO_LARGE)
        } else {
            CubeLutParser.parse(bytes.decodeToString())
        }

    private fun readDocument(uri: String): ByteArray? =
        try {
            application.contentResolver.openInputStream(uri.toUri())?.use { stream ->
                stream.readUpToOneMoreThan(MAX_BYTES)
            }
        } catch (error: IOException) {
            Log.w(TAG, "Could not read the chosen LUT", error)
            null
        } catch (error: SecurityException) {
            Log.w(TAG, "No permission to read the chosen LUT", error)
            null
        }

    private fun save(
        bytes: ByteArray,
        name: String,
        lut: CubeLut,
    ): ReaderLutImport {
        val target = file
        val partial = File(target.parentFile, "$FILE_NAME.partial")
        // The current LUT stays in place until the new one is completely written.
        val isSaved =
            try {
                partial.writeBytes(bytes)
                partial.renameTo(target)
            } catch (error: IOException) {
                Log.w(TAG, "Could not save the reader LUT", error)
                false
            }

        partial.delete()

        return if (isSaved) {
            ReaderLutImport.Imported(name = name, lut = lut.toReaderLut())
        } else {
            ReaderLutImport.Invalid(CubeLutProblem.UNREADABLE)
        }
    }

    private fun displayName(uri: String): String {
        val parsed = uri.toUri()
        val queried =
            try {
                application.contentResolver
                    .query(parsed, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            } catch (error: SecurityException) {
                Log.w(TAG, "No permission to read the LUT's name", error)
                null
            }

        return queried?.takeIf(String::isNotBlank) ?: parsed.lastPathSegment?.substringAfterLast('/') ?: FILE_NAME
    }

    private fun CubeLut.toReaderLut(): ReaderLut {
        val bitmap = Bitmap.createBitmap(toStripPixels(), size * size, size, Bitmap.Config.ARGB_8888)

        return ReaderLut(size = size, texture = bitmap.asImageBitmap())
    }

    private companion object {
        const val FILE_NAME = "reader_lut.cube"
        const val TAG = "ReaderLutStore"

        /** A 64³ table with long decimals and comments stays well under this; anything larger is not a LUT. */
        const val MAX_BYTES = 16 * 1024 * 1024
    }
}

// One byte past the limit shows that the stream is too long without reading all of it.
private fun InputStream.readUpToOneMoreThan(limit: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var remaining = limit + 1
    var read = 0

    while (remaining > 0 && read >= 0) {
        read = read(buffer, 0, minOf(a = buffer.size, b = remaining))

        if (read > 0) {
            output.write(buffer, 0, read)
            remaining -= read
        }
    }

    return output.toByteArray()
}
