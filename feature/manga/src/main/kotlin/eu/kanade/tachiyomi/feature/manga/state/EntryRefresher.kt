package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import kotlinx.coroutines.CancellationException
import java.util.logging.Level
import java.util.logging.Logger

/** J2K's `refreshAll` for one work: details and chapters from its source, stored only when both arrived. */
@Inject
class EntryRefresher(
    private val source: LibraryUpdateSource,
    private val chapterSync: LibraryChapterSync,
    private val webIssues: EntryWebIssues,
) {
    private val logger = Logger.getLogger(EntryRefresher::class.java.name)

    /** Returns null when the work was refreshed, or what to tell the user. */
    @Suppress("TooGenericExceptionCaught") // An extension can throw anything; the user sees its message.
    suspend fun refresh(
        key: WorkKey,
        onRemoved: (List<String>) -> Unit = {},
    ): EntryMessage? {
        if (!source.isAvailable(key.sourceId)) return EntryMessage.SourceUnavailable

        return try {
            val details = source.details(key)
            val chapters = source.chapters(key)

            chapterSync.updateDetails(key = key, details = details, refreshCover = true)
            val synced =
                chapterSync.syncChapters(key = key, chapters = chapters, fetchedAt = System.currentTimeMillis())

            synced?.let { result -> onRemoved(result.removed) }
            null
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Refreshing ${key.sourceId}:${key.path} failed", error)
            EntryMessage.RefreshFailed(
                reason = error.message?.let(::trimmedReason),
                webIssue = webIssues.classify(error),
                hasWebView = key.sourceId != LOCAL_SOURCE_ID && key.sourceId != MERGED_SOURCE_ID,
            )
        }
    }

    /** The installed source's name, or null when it is missing. */
    fun sourceName(sourceId: Long): String? = source.sourceName(sourceId)

    // J2K drops the exception class or HTTP prefix some sources put before ": ".
    private fun trimmedReason(message: String): String = if (": " in message) message.substringAfter(": ") else message
}
