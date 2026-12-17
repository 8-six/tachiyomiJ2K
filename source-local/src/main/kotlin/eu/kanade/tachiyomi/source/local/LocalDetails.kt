package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

private const val DEFAULT_DETAILS_FILE = "info.json"
private const val DEFAULT_LANGUAGE = "other"

internal class LocalDetails(
    private val roots: LocalRoots,
) {
    private val reader = Json { ignoreUnknownKeys = true }

    private val writer = Json { prettyPrint = true }

    /** The first JSON file of the title, whatever its name. A file that cannot be parsed counts as absent. */
    fun read(mangaUrl: String): MangaJson? {
        val file = roots.children(mangaUrl).firstOrNull { it.isDetailsFile() } ?: return null

        return try {
            decode(file)
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun language(mangaUrl: String): String = read(mangaUrl)?.lang ?: DEFAULT_LANGUAGE

    /**
     * Writes the details of [manga] next to its chapters, or for a title only in a picked folder, which is only
     * read, in a folder of the same name on disk. False when the title has no folder or the write fails.
     */
    @Suppress("DEPRECATION") // genre is deprecated in the extension ABI but still what the host stores.
    fun write(
        manga: SManga,
        language: String?,
    ): Boolean {
        val directory = roots.mangaDirectories(manga.url).firstOrNull() ?: diskCopyFolder(manga.url) ?: return false
        val target =
            directory.listInside().firstOrNull { it.isFile && it.extension.equals("json", ignoreCase = true) }
                ?: File(directory, DEFAULT_DETAILS_FILE)
        val details =
            MangaJson(
                title = manga.title,
                author = manga.author,
                artist = manga.artist,
                description = manga.description,
                genre = manga.genre?.split(", "),
                status = manga.status,
                lang = language,
            )

        return replaceFile(target, writer.encodeToString(details).toByteArray())
    }

    private fun diskCopyFolder(mangaUrl: String): File? =
        roots
            .directories()
            .firstOrNull()
            ?.resolveInside(mangaUrl)
            ?.takeIf { folder -> roots.mangaFolders(mangaUrl).isNotEmpty() && (folder.isDirectory || folder.mkdirs()) }

    private fun decode(file: LocalFile): MangaJson? {
        val bytes = file.openStream()?.use { it.readAtMost(LocalLimits.METADATA_BYTES) }

        return bytes?.let { reader.decodeFromString<MangaJson>(String(it, Charsets.UTF_8)) }
    }

    private fun LocalFile.isDetailsFile(): Boolean = !isDirectory && extension.equals("json", ignoreCase = true)
}

/** Writes beside the file and moves it over, so a failed write keeps the old content. */
internal fun replaceFile(
    target: File,
    bytes: ByteArray,
): Boolean {
    val temp = File(target.parentFile, "${target.name}.tmp")

    return try {
        temp.writeBytes(bytes)
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        true
    } catch (_: IOException) {
        temp.delete()
        false
    }
}
