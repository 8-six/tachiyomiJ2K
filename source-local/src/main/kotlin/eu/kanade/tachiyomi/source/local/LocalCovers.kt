@file:Suppress("MissingUseCall") // Streams are opened for the caller or closed by use here.

package eu.kanade.tachiyomi.source.local

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

private const val COVER_NAME = "cover.jpg"

internal class LocalCovers(
    private val roots: LocalRoots,
) {
    /** The cover.* image of the title in the first root that has one, picked folders first. */
    fun find(mangaUrl: String): LocalFile? = roots.mangaFolders(mangaUrl).firstNotNullOfOrNull { coverIn(it) }

    /**
     * Stores [input] as the cover of the title in the first folder on disk and returns the file, or null when it
     * fails. A title from a picked folder gets its cover there too, since a picked folder is only read.
     */
    fun write(
        mangaUrl: String,
        input: InputStream,
    ): File? =
        input.use { stream ->
            val directory = roots.directories().firstOrNull()?.resolveInside(mangaUrl)

            directory?.let { target -> store(target, stream) }
        }

    /** Copies the cover of the chapter file into the title folder. */
    fun extract(
        format: LocalFormat,
        mangaUrl: String,
    ): File? =
        format.openPages()?.use { pages ->
            pages.coverName?.let { name -> pages.open(name) }?.let { stream -> write(mangaUrl, stream) }
        }

    private fun coverIn(directory: LocalFile): LocalFile? =
        directory.children().firstOrNull { file ->
            !file.isDirectory && file.nameWithoutExtension == "cover" &&
                ImageFiles.isImage(file.name) { file.openStream() }
        }

    private fun store(
        directory: File,
        input: InputStream,
    ): File? {
        val target = coverIn(DiskFile(directory))?.diskFile ?: File(directory, COVER_NAME)
        val temp = File(directory, "$COVER_NAME.tmp")

        return try {
            directory.mkdirs()
            BoundedInputStream(input, LocalLimits.IMAGE_BYTES).use { bounded ->
                temp.outputStream().use { output -> bounded.copyTo(output) }
            }

            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            target
        } catch (_: IOException) {
            temp.delete()
            null
        }
    }
}
