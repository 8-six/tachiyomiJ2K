package eu.kanade.tachiyomi.novel.document

import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

// 8SIX -->

internal class NovelDocumentRepository(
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
        chapter: SChapter,
        options: ChapterLoadOptions = ChapterLoadOptions(),
        cachedSource: suspend (ChapterHtml) -> NovelDocumentSource,
    ): Loaded =
        withContext(Dispatchers.IO) {
            suspend fun loadFrom(source: NovelDocumentSource): Loaded {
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

            if (epub != null) return@withContext loadFrom(epub)
            val force = options.purpose == ChapterLoadPurpose.RELOAD
            val local = downloaded?.let { loadFrom(it) }
            if (!force && local?.result is NovelChapterResult.Ready) return@withContext local

            if (!force) {
                val raw = cached()
                if (raw != null) {
                    val previous = loadFrom(cachedSource(raw))
                    if (previous.result is NovelChapterResult.Ready) return@withContext previous
                    coroutineContext.ensureActive()
                    invalidate(raw.html)
                }
            }

            val fresh =
                online?.let { loadFrom(it) }
                    ?: Loaded(NovelChapterResult.Failed(ChapterFailure(ChapterFailureKind.UNAVAILABLE)))
            val result = fresh.result
            coroutineContext.ensureActive()
            if (result is NovelChapterResult.Ready) {
                if (options.purpose != ChapterLoadPurpose.PREVIEW) cache(result.snapshot.html)
                return@withContext fresh
            }
            if (force && local != null) {
                val fallback = local.result as? NovelChapterResult.Ready
                if (fallback != null) return@withContext local.copy(result = fallback.copy(warnings = listOf(ChapterWarning.RELOAD_FAILED)))
            }
            fresh
        }
}
// 8SIX <--
