package eu.kanade.tachiyomi.data.local

import android.app.Application
import android.net.Uri
import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/**
 * Copies of archives from picked folders. ZIP, RAR and EPUB readers need random access, which a document stream
 * does not give. A copy is reused while the document keeps its size and date, and the oldest go past the cap.
 */
@Inject
@SingleIn(AppScope::class)
class DocumentTreeCache(
    application: Application,
) {
    private val directory = File(application.cacheDir, DIRECTORY)

    internal fun copy(
        uri: Uri,
        entry: DocumentEntry,
        open: () -> InputStream?,
    ): File? =
        synchronized(this) {
            val target = File(directory, key(uri, entry))

            if (target.isFile && target.length() == entry.size) {
                target.setLastModified(System.currentTimeMillis())
                target
            } else {
                write(target, open)?.also { trim(keep = it) }
            }
        }

    private fun write(
        target: File,
        open: () -> InputStream?,
    ): File? {
        val temp = File(directory, "${target.name}.tmp")

        return try {
            directory.mkdirs()
            open()?.use { input -> temp.outputStream().use { output -> input.copyTo(output) } } ?: return null

            if (temp.renameTo(target)) target else null
        } catch (error: IOException) {
            Log.w(TAG, "Cannot copy ${target.name}", error)
            null
        } finally {
            temp.delete()
        }
    }

    private fun trim(keep: File) {
        val files =
            directory
                .listFiles()
                .orEmpty()
                .asSequence()
                .filter { it.isFile && it != keep }
                .sortedBy { it.lastModified() }
                .toList()

        var total = files.sumOf { it.length() } + keep.length()

        for (file in files) {
            if (total <= MAX_BYTES) break
            total -= file.length()
            file.delete()
        }
    }

    // The date and size are in the name, so an edited document gets a new copy and the old one ages out.
    private fun key(
        uri: Uri,
        entry: DocumentEntry,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray())
        val hash = digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
        val extension = entry.name.substringAfterLast('.', missingDelimiterValue = "").lowercase()

        return "$hash-${entry.size}-${entry.lastModified}.$extension"
    }

    private companion object {
        const val TAG = "DocumentTreeCache"
        const val DIRECTORY = "local_folders"
        const val MAX_BYTES = 512L * 1024 * 1024
    }
}
