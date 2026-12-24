package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's `refreshAll` for one work: chapters and details from its source, in one call when the source answers both
 * at once. Otherwise the chapters are asked for first and stored as soon as they arrive, so a slow or rate limited
 * details page does not hold the list back.
 */
@Inject
class EntryRefresher(
    private val source: LibraryUpdateSource,
    private val chapterSync: LibraryChapterSync,
    private val webIssues: EntryWebIssues,
) {
    private val logger = Logger.getLogger(EntryRefresher::class.java.name)

    /**
     * Returns null when the work was refreshed, or what to tell the user. [onChaptersStored] runs once the chapters
     * are in the database, while the details may still be on their way.
     */
    @Suppress("TooGenericExceptionCaught") // An extension can throw anything; the user sees its message.
    suspend fun refresh(
        key: WorkKey,
        onRemoved: (List<String>) -> Unit = {},
        onChaptersStored: suspend () -> Unit = {},
    ): EntryMessage? {
        if (!source.isAvailable(key.sourceId)) return EntryMessage.SourceUnavailable

        return try {
            val store: suspend (List<SourceChapter>) -> Unit = { chapters ->
                val synced =
                    chapterSync.syncChapters(key = key, chapters = chapters, fetchedAt = System.currentTimeMillis())

                synced?.let { result -> onRemoved(result.removed) }
                onChaptersStored()
            }

            val together = source.together(key)

            if (together == null) {
                refreshApart(key = key, store = store)
            } else {
                store(together.chapters)
                chapterSync.updateDetails(key = key, details = together.details, refreshCover = true)
            }

            null
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Refreshing ${key.sourceId}:${key.path} failed", error)

            val issue = webIssues.classify(error)
            val hasSite = key.sourceId != LOCAL_SOURCE_ID && key.sourceId != MERGED_SOURCE_ID

            EntryMessage.RefreshFailed(
                reason = error.message?.let(::trimmedReason),
                webIssue = issue,
                hasWebView = hasSite && issue != CatalogWebIssue.NETWORK,
            )
        }
    }

    // A supervisor scope: one request that fails leaves the other to answer.
    private suspend fun refreshApart(
        key: WorkKey,
        store: suspend (List<SourceChapter>) -> Unit,
    ) {
        supervisorScope {
            val chapters = async(start = CoroutineStart.UNDISPATCHED) { source.chapters(key) }
            val details = async(start = CoroutineStart.UNDISPATCHED) { source.details(key) }

            store(chapters.await())
            chapterSync.updateDetails(key = key, details = details.await(), refreshCover = true)
        }
    }

    /** The installed source's name, or null when it is missing. */
    fun sourceName(sourceId: Long): String? = source.sourceName(sourceId)

    // J2K drops the exception class or HTTP prefix some sources put before ": ".
    private fun trimmedReason(message: String): String = if (": " in message) message.substringAfter(": ") else message
}
