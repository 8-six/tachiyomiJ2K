package eu.kanade.tachiyomi.data.reader.page

import android.app.Application
import android.graphics.Bitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import coil3.toBitmap
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.reader.manga.state.ExportedPage
import eu.kanade.tachiyomi.feature.reader.manga.state.PageImage
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderPageExport
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelImageExport
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** A book's illustration leaves the novel reader the way a manga page does: decoded, then saved or shared as PNG. */
@Inject
@ContributesBinding(AppScope::class)
class AppNovelImageExport(
    private val application: Application,
    private val pages: ReaderPageExport,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : NovelImageExport {
    override suspend fun save(
        source: String,
        workTitle: String,
    ): Boolean {
        val page = read(source = source, workTitle = workTitle)

        return page != null && pages.save(page)
    }

    override suspend fun share(
        source: String,
        workTitle: String,
    ): String? = read(source = source, workTitle = workTitle)?.let { page -> pages.share(page) }

    private suspend fun read(
        source: String,
        workTitle: String,
    ): ExportedPage? =
        withContext(ioDispatcher) {
            val request =
                ImageRequest
                    .Builder(application)
                    .data(source)
                    .size(Size.ORIGINAL)
                    .allowHardware(false)
                    .build()
            val result = SingletonImageLoader.get(application).execute(request)

            (result as? SuccessResult)?.let { success ->
                val bytes = ByteArrayOutputStream()

                success.image.toBitmap().compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, bytes)

                ExportedPage(
                    workTitle = workTitle,
                    chapterTitle = "",
                    first = PageImage(number = 1, bytes = bytes.toByteArray()),
                )
            }
        }

    private companion object {
        const val PNG_QUALITY = 100
    }
}
