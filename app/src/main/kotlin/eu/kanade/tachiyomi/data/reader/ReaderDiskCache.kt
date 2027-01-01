package eu.kanade.tachiyomi.data.reader

import android.util.Log
import coil3.disk.DiskCache
import coil3.disk.directory
import eu.kanade.tachiyomi.source.model.Page
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Online chapters already read, kept on disk as J2K does so that reading them again needs no network. The system may
 * empty [folder] at any time, so a failure here only means that the chapter is downloaded again.
 */
class ReaderDiskCache(
    private val folder: File,
    private val pagesAhead: () -> Int,
    private val isIncognito: (sourceId: Long) -> Boolean,
) {
    private val cache by lazy {
        DiskCache
            .Builder()
            .directory(folder)
            .maxSizeBytes((BASE_BYTES * pagesAhead().toDouble().pow(SIZE_EXPONENT)).roundToLong())
            .build()
    }

    fun pageList(
        sourceId: Long,
        chapterPath: String,
    ): List<Page>? =
        read(key("list", sourceId, chapterPath))?.let { bytes ->
            try {
                Json.decodeFromString<List<StoredPage>>(bytes.decodeToString()).map(::restoredPage)
            } catch (error: SerializationException) {
                Log.w(TAG, "Cannot read the stored pages of a chapter", error)
                null
            }
        }

    fun putPageList(
        sourceId: Long,
        chapterPath: String,
        pages: List<Page>,
    ) {
        // A source that extends Page keeps data of its own there, which could not be restored.
        if (pages.any { page -> page.javaClass != Page::class.java }) return

        write(key("list", sourceId, chapterPath), Json.encodeToString(pages.map(::storedPage)).encodeToByteArray())
    }

    fun pageBytes(
        sourceId: Long,
        chapterPath: String,
        page: Page,
    ): ByteArray? = read(pageKey(sourceId = sourceId, chapterPath = chapterPath, page = page))

    fun putPageBytes(
        sourceId: Long,
        chapterPath: String,
        page: Page,
        bytes: ByteArray,
    ) {
        write(pageKey(sourceId = sourceId, chapterPath = chapterPath, page = page), bytes)
    }

    fun novelHtml(
        sourceId: Long,
        chapterPath: String,
    ): String? = read(key("novel", sourceId, chapterPath))?.decodeToString()

    /** J2K leaves no novel text behind in incognito. */
    fun putNovelHtml(
        sourceId: Long,
        chapterPath: String,
        html: String,
    ) {
        if (!isIncognito(sourceId)) write(key("novel", sourceId, chapterPath), html.encodeToByteArray())
    }

    fun size(): Long = cache.size

    /** Empties the cache and returns how many entries it held. */
    fun clear(): Int {
        val entries = folder.listFiles { file -> file.name.endsWith(ENTRY_DATA_SUFFIX) }?.size ?: 0

        cache.clear()

        return entries
    }

    private fun read(key: String): ByteArray? =
        try {
            cache.openSnapshot(key)?.use { snapshot -> snapshot.data.toFile().readBytes() }
        } catch (error: IOException) {
            Log.w(TAG, "Cannot read a stored chapter", error)
            null
        }

    private fun write(
        key: String,
        bytes: ByteArray,
    ) {
        try {
            val editor = cache.openEditor(key) ?: return

            try {
                editor.data.toFile().writeBytes(bytes)
                editor.commit()
            } catch (error: IOException) {
                editor.abort()

                throw error
            }
        } catch (error: IOException) {
            Log.w(TAG, "Cannot store a chapter", error)
        }
    }

    private companion object {
        const val TAG = "ReaderDiskCache"

        // J2K's sizes: about 115 MB for 4 pages ahead, 200 MB for 10 and 300 MB for 20.
        const val BASE_BYTES = 50L * 1024 * 1024
        const val SIZE_EXPONENT = 0.6

        // Coil keeps an entry's metadata in ".0" and its data in ".1".
        const val ENTRY_DATA_SUFFIX = ".1"
    }
}

private fun key(
    kind: String,
    sourceId: Long,
    vararg parts: String?,
): String = listOf(kind, sourceId, *parts).joinToString("\n")

private fun pageKey(
    sourceId: Long,
    chapterPath: String,
    page: Page,
): String = key("page", sourceId, chapterPath, page.number.toString(), page.url, page.imageUrl)

@Suppress("DEPRECATION") // Old extensions tell pages apart by index.
private fun storedPage(page: Page): StoredPage =
    StoredPage(index = page.index, url = page.url, imageUrl = page.imageUrl, musicKey = page.musicKey)

@Suppress("DEPRECATION") // Only this constructor sets the index.
private fun restoredPage(page: StoredPage): Page =
    Page(index = page.index, url = page.url, imageUrl = page.imageUrl).apply { musicKey = page.musicKey }
