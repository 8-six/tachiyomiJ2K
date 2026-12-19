package eu.kanade.tachiyomi.core.novel.document

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

@Suppress("LongParameterList") // Each source and cache hook is optional, and callers pass the ones they have by name.
class NovelDocumentRepository(
    private val ioDispatcher: CoroutineDispatcher,
    private val online: NovelDocumentSource?,
    private val downloaded: NovelDocumentSource? = null,
    private val epub: NovelDocumentSource? = null,
    private val cached: suspend () -> ChapterHtml? = { null },
    private val cache: (String) -> Unit = {},
    private val invalidate: (String) -> Unit = {},
) {
    data class Loaded(
        val result: NovelChapterResult,
        val resources: Map<ResourceKey, NovelResourceResult.Reference> = emptyMap(),
    )

    suspend fun load(
        chapter: NovelChapterRef,
        options: ChapterLoadOptions = ChapterLoadOptions(),
        cachedSource: suspend (ChapterHtml) -> NovelDocumentSource,
    ): Loaded =
        withContext(ioDispatcher) {
            if (epub != null) loadFrom(epub, chapter, options) else loadLibrary(chapter, options, cachedSource)
        }

    private suspend fun loadLibrary(
        chapter: NovelChapterRef,
        options: ChapterLoadOptions,
        cachedSource: suspend (ChapterHtml) -> NovelDocumentSource,
    ): Loaded {
        val isReload = options.purpose == ChapterLoadPurpose.RELOAD
        val local = downloaded?.let { loadFrom(it, chapter, options) }
        val reused =
            when {
                isReload -> null
                local?.result is NovelChapterResult.Ready -> local
                else -> loadCached(chapter, options, cachedSource)
            }

        return reused ?: loadOnline(chapter, options, fallback = local.takeIf { isReload })
    }

    private suspend fun loadCached(
        chapter: NovelChapterRef,
        options: ChapterLoadOptions,
        cachedSource: suspend (ChapterHtml) -> NovelDocumentSource,
    ): Loaded? {
        val raw = cached() ?: return null
        val previous = loadFrom(cachedSource(raw), chapter, options)

        if (previous.result !is NovelChapterResult.Ready) {
            currentCoroutineContext().ensureActive()
            invalidate(raw.html)
        }

        return previous.takeIf { it.result is NovelChapterResult.Ready }
    }

    // A failed reload keeps the downloaded copy readable instead of replacing it with the error.
    private suspend fun loadOnline(
        chapter: NovelChapterRef,
        options: ChapterLoadOptions,
        fallback: Loaded?,
    ): Loaded {
        val fresh =
            online?.let { loadFrom(it, chapter, options) }
                ?: Loaded(NovelChapterResult.Failed(ChapterFailure(ChapterFailureKind.UNAVAILABLE)))
        val result = fresh.result

        currentCoroutineContext().ensureActive()

        if (result is NovelChapterResult.Ready && options.purpose != ChapterLoadPurpose.PREVIEW) {
            cache(result.snapshot.html)
        }

        return if (result is NovelChapterResult.Ready) fresh else fallback?.withReloadWarning() ?: fresh
    }

    private suspend fun loadFrom(
        source: NovelDocumentSource,
        chapter: NovelChapterRef,
        options: ChapterLoadOptions,
    ): Loaded {
        val result = source.loadChapter(chapter, options)
        val resources =
            if (result is NovelChapterResult.Ready) {
                buildMap {
                    result.document.resources.keys.forEach { key ->
                        val reference = source.loadResource(key) as? NovelResourceResult.Reference

                        if (reference != null) put(key, reference)
                    }
                }
            } else {
                emptyMap()
            }

        return Loaded(result, resources)
    }

    private fun Loaded.withReloadWarning(): Loaded? =
        (result as? NovelChapterResult.Ready)?.let { ready ->
            copy(result = ready.copy(warnings = listOf(ChapterWarning.RELOAD_FAILED)))
        }
}
