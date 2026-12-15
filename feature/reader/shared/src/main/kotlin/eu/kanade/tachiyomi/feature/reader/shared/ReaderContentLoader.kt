package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.core.domain.WorkKey

/** Loads the content of one chapter. Local to the device, or from a source once network sources are wired. */
interface ReaderContentLoader {
    suspend fun mangaPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>>

    suspend fun mangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap>

    /** Best-effort warm-up for an upcoming page; failures are ignored and the page request reports them later. */
    suspend fun prefetchMangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    )

    suspend fun novelText(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<String>
}
