package eu.kanade.tachiyomi.core.novel.document

interface NovelDocumentSource {
    suspend fun loadChapter(
        chapter: NovelChapterRef,
        options: ChapterLoadOptions,
    ): NovelChapterResult

    suspend fun loadResource(key: ResourceKey): NovelResourceResult
}
