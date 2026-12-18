package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader

internal fun seedChapters(
    database: TachiDatabase,
    workId: Long,
    paths: List<String>,
) {
    paths.forEachIndexed { index, path ->
        insertChapter(
            database = database,
            workId = workId,
            path = path,
            title = "Chapter ${index + 1}",
            sourceOrder = (paths.size - 1 - index).toLong(),
        )
    }
}

internal fun insertNovelWork(database: TachiDatabase): Long {
    database.libraryQueries.insertWork(
        source_id = 7L,
        path = "/work",
        title = "Work",
        kind = MediaKind.NOVEL.name,
        favorite = true,
        artist = null,
        author = null,
        description = null,
        status = 0,
        thumbnail_url = null,
        date_added = 0,
        chapter_flags = 0,
        viewer_flags = 0,
    )

    return database.libraryQueries
        .workByKey(7L, "/work")
        .executeAsOne()
        .id
}

internal fun insertChapter(
    database: TachiDatabase,
    workId: Long,
    path: String,
    title: String,
    sourceOrder: Long,
) {
    database.libraryQueries.insertChapter(
        work_id = workId,
        path = path,
        title = title,
        source_order = sourceOrder,
        position = 0,
        read = false,
        bookmarked = false,
    )
}

internal class RecordingContentLoader(
    private val textsByChapter: Map<String, String> = emptyMap(),
    private val htmlByChapter: Map<String, String> = emptyMap(),
    private val prefetchNovelResult: suspend (String) -> Boolean = { true },
    private val chapterDownloadedResult: (suspend (String) -> Boolean)? = null,
) : ReaderContentLoader {
    var isDownloaded: Boolean = false
    var isOnline: Boolean = true
    val novelPrefetchCalls = mutableListOf<Pair<String, ContentOrigin>>()
    val novelTextRequests = mutableListOf<String>()
    var chapterDownloadedChecks: Int = 0
        private set
    var networkAvailableChecks: Int = 0
        private set

    override suspend fun mangaPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>> = ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE)

    override suspend fun mangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap> = ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE)

    override suspend fun prefetchMangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ) = Unit

    override suspend fun novelText(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<String> {
        novelTextRequests += chapterPath

        return ChapterContentResult.Ready(textsByChapter[chapterPath] ?: "text")
    }

    override suspend fun novelChapter(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<NovelChapterContent> =
        when (val text = novelText(key = key, chapterPath = chapterPath)) {
            is ChapterContentResult.Failed -> {
                text
            }

            is ChapterContentResult.Ready -> {
                ChapterContentResult.Ready(NovelChapterContent(text = text.content, html = htmlByChapter[chapterPath]))
            }
        }

    override suspend fun isChapterDownloaded(
        key: WorkKey,
        chapterPath: String,
    ): Boolean {
        chapterDownloadedChecks += 1

        val customResult = chapterDownloadedResult

        return if (customResult != null) customResult(chapterPath) else isDownloaded
    }

    override suspend fun isNetworkAvailable(key: WorkKey): Boolean {
        networkAvailableChecks += 1

        return isOnline
    }

    override suspend fun prefetchMangaChapter(
        key: WorkKey,
        chapterPath: String,
        origin: ContentOrigin,
    ): Boolean = false

    override suspend fun prefetchNovelChapter(
        key: WorkKey,
        chapterPath: String,
        origin: ContentOrigin,
    ): Boolean {
        novelPrefetchCalls += chapterPath to origin

        return prefetchNovelResult(chapterPath)
    }
}
