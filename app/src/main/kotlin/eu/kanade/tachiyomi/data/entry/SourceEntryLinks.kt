package eu.kanade.tachiyomi.data.entry

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.data.merge.MergedChapterPath
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.source.SourceEntries
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.feature.manga.state.EntryLinkChapter
import eu.kanade.tachiyomi.feature.manga.state.EntryLinks
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Web addresses for share and open in browser, as J2K's details screen asks an [HttpSource] for them. Local works and
 * sources that are not installed or not online have none. As in J2K, a merged work's address is the one of the source
 * its details come from, and a merged chapter's the one of the source that has it.
 */
@Inject
@ContributesBinding(AppScope::class)
class SourceEntryLinks(
    private val registry: SourceRegistry,
    private val merges: MergeRepository,
    private val entries: SourceEntries,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : EntryLinks {
    private val logger = Logger.getLogger(SourceEntryLinks::class.java.name)

    override suspend fun workUrl(key: WorkKey): String? =
        detailsKey(key)?.let { owner ->
            val manga = entries.work(owner)

            withSource(owner) { source -> source.getMangaUrl(manga) }
        }

    private suspend fun detailsKey(key: WorkKey): WorkKey? =
        if (key.sourceId == MERGED_SOURCE_ID) {
            val members = merges.getMembers(key)

            (members.firstOrNull { member -> member.isInfo } ?: members.firstOrNull())?.memberKey
        } else {
            key
        }

    // J2K asks for the chapter's own address first and falls back to the one built from the work's.
    override suspend fun chapterUrl(
        key: WorkKey,
        chapter: EntryLinkChapter,
    ): String? {
        val origin = MergedChapterPath.resolve(workKey = key, chapterPath = chapter.path)
        val manga = entries.work(origin.memberKey)
        val stored = entries.chapter(key = origin.memberKey, chapterPath = origin.chapterPath)
        val sChapter = stored.namedAs(chapter)

        return withSource(origin.memberKey) { source ->
            val own = source.getChapterUrl(sChapter)

            own.ifBlank { source.getChapterUrl(manga, sChapter) }
        }
    }

    @Suppress("TooGenericExceptionCaught") // An extension can throw anything while it builds an address.
    private suspend fun withSource(
        key: WorkKey,
        block: (HttpSource) -> String?,
    ): String? {
        val source = registry.get(key.sourceId) as? HttpSource ?: return null

        return withContext(ioDispatcher) {
            try {
                extensionCall { block(source) }?.takeIf { url -> url.isNotBlank() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logger.log(Level.WARNING, "No web address for ${key.sourceId}:${key.path}", error)
                null
            }
        }
    }
}

// Older extensions read chapter_number, with -1 for no number, so both fields are filled.
@Suppress("DEPRECATION")
private fun SChapter.namedAs(chapter: EntryLinkChapter): SChapter =
    also { sChapter ->
        sChapter.name = chapter.title
        sChapter.number = chapter.chapterNumber?.toString()
        sChapter.chapter_number = chapter.chapterNumber?.toFloat() ?: -1f
    }
