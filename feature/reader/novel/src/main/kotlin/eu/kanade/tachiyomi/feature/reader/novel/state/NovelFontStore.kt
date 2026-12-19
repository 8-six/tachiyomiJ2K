package eu.kanade.tachiyomi.feature.reader.novel.state

import android.app.Application
import android.graphics.Typeface
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Keeps imported fonts as J2K does, in `files/fonts`, so they keep working when the chosen document moves. */
@Inject
@ContributesBinding(AppScope::class)
class NovelFontStore(
    private val application: Application,
) : NovelFontFiles {
    private val directory: File
        get() = File(application.filesDir, DIRECTORY)

    override fun fonts(): List<NovelImportedFont> =
        directory
            .listFiles()
            .orEmpty()
            .asSequence()
            .filter { file -> file.isFile && NovelFontValidation.isFontName(file.name) }
            .map { file -> NovelImportedFont(name = file.name, path = file.absolutePath) }
            .sortedBy { font -> font.displayName.lowercase() }
            .toList()

    override fun import(uri: String): NovelFontImport {
        val name = NovelFontValidation.fileName(displayName(uri))

        if (!NovelFontValidation.isFontName(name)) return NovelFontImport.Failed(NovelFontProblem.UNSUPPORTED_TYPE)

        val folder = directory.apply { mkdirs() }
        // The partial copy has no font extension, so fonts() never lists it, and a font being replaced stays usable.
        val partial = File(folder, "$name.partial")
        val result = copyAndCheck(uri = uri, name = name, partial = partial)

        partial.delete()

        return result
    }

    override fun delete(name: String): Boolean {
        val file = File(directory, name)

        return file.name == name && file.isFile && file.delete()
    }

    private fun copyAndCheck(
        uri: String,
        name: String,
        partial: File,
    ): NovelFontImport {
        val size =
            copyDocument(uri = uri, target = partial) ?: return NovelFontImport.Failed(NovelFontProblem.UNREADABLE)
        val header = partial.inputStream().use { stream -> stream.readHeader() }
        val problem =
            NovelFontValidation.problem(fileName = name, header = header, size = size)
                ?: NovelFontProblem.NOT_A_FONT.takeUnless { isLoadable(partial) }

        val target = File(directory, name)

        return when {
            problem != null -> {
                NovelFontImport.Failed(problem)
            }

            partial.renameTo(target) -> {
                NovelFontImport
                    .Imported(NovelImportedFont(name = name, path = target.absolutePath))
            }

            else -> {
                NovelFontImport.Failed(NovelFontProblem.UNREADABLE)
            }
        }
    }

    // The copied size, or null when the document could not be read; a copy past the limit stops one buffer later.
    private fun copyDocument(
        uri: String,
        target: File,
    ): Long? =
        try {
            application.contentResolver.openInputStream(uri.toUri())?.use { input ->
                target.outputStream().use { output -> input.copyUpToOneMoreThan(NovelFontValidation.MAX_BYTES, output) }
            }
        } catch (error: IOException) {
            Log.w(TAG, "Could not copy the chosen font", error)
            null
        } catch (error: SecurityException) {
            Log.w(TAG, "No permission to read the chosen font", error)
            null
        }

    // A file that starts like a font can still be broken; the system loader is the last word, as in J2K.
    private fun isLoadable(file: File): Boolean =
        try {
            Typeface.Builder(file).build() != null
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "The chosen font could not be loaded", error)
            false
        }

    private fun displayName(uri: String): String {
        val parsed = uri.toUri()
        val queried =
            try {
                application.contentResolver
                    .query(parsed, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            } catch (error: SecurityException) {
                Log.w(TAG, "No permission to read the font's name", error)
                null
            }

        return queried?.takeIf(String::isNotBlank) ?: parsed.lastPathSegment?.substringAfterLast('/').orEmpty()
    }

    private companion object {
        const val DIRECTORY = "fonts"
        const val TAG = "NovelFontStore"
    }
}

private fun InputStream.copyUpToOneMoreThan(
    limit: Long,
    output: OutputStream,
): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var copied = 0L
    var read = 0

    while (copied <= limit && read >= 0) {
        read = read(buffer)

        if (read > 0) {
            output.write(buffer, 0, read)
            copied += read
        }
    }

    return copied
}

private fun InputStream.readHeader(): ByteArray {
    val header = ByteArray(NovelFontValidation.HEADER_SIZE)
    val read = read(header)

    return header.copyOf(newSize = read.coerceAtLeast(0))
}
