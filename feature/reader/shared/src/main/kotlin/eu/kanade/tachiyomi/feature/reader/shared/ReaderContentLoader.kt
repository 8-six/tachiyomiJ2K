package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ContentOrigin

/** Loads local, downloaded, or remote chapter content and exposes preload and availability checks. */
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

    /**
     * The page's encoded bytes, as stored or sent by the site, for saving, sharing or a cover. A loader that only
     * draws pages keeps this default, and those actions then report the page as unreadable.
     */
    suspend fun mangaPageBytes(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ByteArray> = ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE)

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

    /**
     * The chapter's flat text with the HTML it came from, so the reader can draw its rich blocks. A loader without the
     * HTML returns [novelText] alone, and the reader then shows the plain text.
     */
    suspend fun novelChapter(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<NovelChapterContent> =
        when (val text = novelText(key = key, chapterPath = chapterPath)) {
            is ChapterContentResult.Failed -> text
            is ChapterContentResult.Ready -> ChapterContentResult.Ready(NovelChapterContent(text = text.content))
        }

    /** Whether a downloaded artifact exists for [chapterPath], without reading it. */
    suspend fun isChapterDownloaded(
        key: WorkKey,
        chapterPath: String,
    ): Boolean

    /** Whether [key] can be loaded from the network path: always true for local source chapters. */
    suspend fun isNetworkAvailable(key: WorkKey): Boolean

    /**
     * Best-effort warm-up for an upcoming manga chapter from [origin] only. Returns true when the page names are ready
     * and cached, false on failure, missing content, or missing source. DOWNLOADED reads only the downloaded artifact;
     * NETWORK reads the local source for source id 0 or the remote source, never falling back to the other origin.
     */
    suspend fun prefetchMangaChapter(
        key: WorkKey,
        chapterPath: String,
        origin: ContentOrigin,
    ): Boolean

    /**
     * Best-effort warm-up for an upcoming novel chapter from [origin] only. Returns true when the text is ready and
     * cached, false on failure, missing content, or missing source. DOWNLOADED reads only the downloaded artifact;
     * NETWORK reads the local source for source id 0 or the remote source, never falling back to the other origin.
     */
    suspend fun prefetchNovelChapter(
        key: WorkKey,
        chapterPath: String,
        origin: ContentOrigin,
    ): Boolean
}
