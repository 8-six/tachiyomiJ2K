package eu.kanade.tachiyomi.data.reader.page

import android.util.Log
import eu.kanade.tachiyomi.feature.reader.manga.state.ExportedPage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * J2K's ReaderViewModel.saveImage(s) and shareImage(s): one page keeps its own format, two pages are joined into one
 * JPEG; saved pages go to the gallery under [picturesFolder], and the shared page replaces whatever [shareFolder]
 * held, so only the last shared page stays in the cache.
 */
internal class PageExporter(
    private val gallery: PageGallery,
    private val picturesFolder: (workTitle: String) -> String,
    private val shareFolder: File,
    private val uriOf: (File) -> String,
    private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun save(page: ExportedPage): Boolean =
        withContext(ioDispatcher) {
            val file = page.toFile()

            file != null && gallery.save(file = file, folder = picturesFolder(page.workTitle))
        }

    suspend fun share(page: ExportedPage): String? =
        withContext(ioDispatcher) {
            page.toFile()?.let { file -> writeShared(file) }
        }

    private fun writeShared(file: PageFile): String? =
        try {
            shareFolder.deleteRecursively()
            shareFolder.mkdirs()
            val written = File(shareFolder, file.name).apply { writeBytes(file.bytes) }

            uriOf(written)
        } catch (error: IOException) {
            Log.w(TAG, "Cannot write the shared page", error)
            null
        }

    private fun ExportedPage.toFile(): PageFile? {
        val second = second
        val numbers = listOfNotNull(first.number, second?.number)
        val image =
            if (second == null) {
                PageImageType.detect(first.bytes)?.let { type -> type to first.bytes }
            } else {
                val joined =
                    PageJoiner.join(
                        first = first.bytes,
                        second = second.bytes,
                        isFirstOnLeft = isFirstOnLeft,
                        background = background,
                    )

                joined?.let { bytes -> PageImageType.JPEG to bytes }
            }

        return image?.let { (type, bytes) ->
            PageFile(
                name =
                    PageFileNames.fileName(
                        workTitle = workTitle,
                        chapterTitle = chapterTitle,
                        pageNumbers = numbers,
                        extension = type.extension,
                    ),
                mimeType = type.mimeType,
                bytes = bytes,
            )
        }
    }

    private companion object {
        const val TAG = "PageExporter"
    }
}
