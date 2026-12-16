package eu.kanade.tachiyomi.core.novel.document

sealed interface NovelChapterResult {
    data class Ready(
        val document: NovelChapterDocument,
        val warnings: List<ChapterWarning> = emptyList(),
        val snapshot: ChapterHtml,
    ) : NovelChapterResult

    data class Failed(
        val failure: ChapterFailure,
    ) : NovelChapterResult
}
