package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.data.update.ChapterListWriter
import eu.kanade.tachiyomi.core.data.update.numbered
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.MergedMembers
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.database.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * J2K's `MergedSource`: a source with no network of its own. A work of [MERGED_SOURCE_ID] is made of member works of
 * other sources; its chapters are the members' chapters combined by [MergedChapters], and its details follow the info
 * member. [sources] reaches the members' own sources. [isDuplicateReadMarked] is read on every refresh.
 */
class MergedSource(
    database: TachiDatabase,
    private val sources: LibraryUpdateSource,
    private val ioDispatcher: CoroutineDispatcher,
    isDuplicateReadMarked: () -> Boolean = { false },
) {
    private val queries: LibraryQueries = database.libraryQueries
    private val writer = ChapterListWriter(queries, isDuplicateReadMarked)
    private val progress = MergedReadProgress(queries)

    /** The combined chapters from what the members have stored; reads no network. */
    suspend fun chapters(mergeKey: WorkKey): List<SourceChapter> =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()

                if (merge == null) emptyList() else combineStored(merge.id)
            }
        }

    /**
     * Fetches the members that take chapter updates, then writes every fetched member and the merged work in one
     * transaction. A member that fails is skipped and keeps its stored chapters; the first failure is thrown only when
     * the merge ends up with no chapters, as in J2K. Returns null when the merged work is not stored.
     */
    suspend fun refresh(
        mergeKey: WorkKey,
        fetchedAt: Long,
    ): MergedRefresh? {
        val members = withContext(ioDispatcher) { members(mergeKey) } ?: return null

        check(members.isNotEmpty()) { "Merged work $mergeKey has no members" }

        val fetch = fetchMembers(members)

        currentCoroutineContext().ensureActive()

        return withContext(NonCancellable + ioDispatcher) {
            queries.transactionWithResult {
                val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()

                merge?.let { work -> writeMerge(work = work, fetch = fetch, fetchedAt = fetchedAt) }
            }
        }
    }

    /** The info member's details (fetched, or stored when its source fails), its title included. */
    suspend fun details(mergeKey: WorkKey): SourceWorkDetails {
        val info =
            withContext(ioDispatcher) {
                val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOne()
                val rows = queries.mergedMembers(merge.id).executeAsList()

                rows.firstOrNull { row -> row.is_info } ?: rows.first()
            }

        val infoKey = WorkKey(sourceId = info.member_source_id, path = info.member_path)

        return fetchDetails(infoKey) ?: withContext(ioDispatcher) { storedDetails(infoKey) }
    }

    @Suppress("SwallowedException") // The stored details stand in, as in J2K.
    private suspend fun fetchDetails(infoKey: WorkKey): SourceWorkDetails? =
        if (sources.isAvailable(infoKey.sourceId)) {
            try {
                sources.details(infoKey)
            } catch (error: CancellationException) {
                throw error
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                null
            }
        } else {
            null
        }

    private fun storedDetails(key: WorkKey): SourceWorkDetails {
        val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

        return SourceWorkDetails(
            title = work.title,
            author = work.author,
            artist = work.artist,
            description = work.description,
            genres = queries.genresByWork(work.id).executeAsList(),
            status = work.status.toInt(),
            thumbnailUrl = work.thumbnail_url,
        )
    }

    private fun members(mergeKey: WorkKey): List<MergedMembers>? {
        val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()

        return merge?.let { work -> queries.mergedMembers(work.id).executeAsList() }
    }

    private suspend fun fetchMembers(members: List<MergedMembers>): MemberFetch {
        val semaphore = Semaphore(MAX_PARALLEL_MEMBERS)
        val updating =
            members
                .filter { row -> row.get_chapter_updates && sources.isAvailable(row.member_source_id) }
                .map { row -> WorkKey(sourceId = row.member_source_id, path = row.member_path) }

        val outcomes =
            coroutineScope {
                updating
                    .map { key -> async { semaphore.withPermit { key to fetchMember(key) } } }
                    .awaitAll()
            }

        return MemberFetch(
            chapters =
                outcomes.mapNotNull { (key, outcome) ->
                    outcome.getOrNull()?.let { chapters -> key to chapters }
                },
            error = outcomes.firstNotNullOfOrNull { (_, outcome) -> outcome.exceptionOrNull() },
        )
    }

    private suspend fun fetchMember(key: WorkKey): Result<List<SourceChapter>> =
        try {
            Result.success(sources.chapters(key))
        } catch (error: CancellationException) {
            throw error
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            Result.failure(error)
        }

    private fun writeMerge(
        work: Work,
        fetch: MemberFetch,
        fetchedAt: Long,
    ): MergedRefresh {
        for ((key, chapters) in fetch.chapters) {
            val member = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            // As in the plain update, an empty list leaves the member's chapters alone.
            if (member != null && chapters.isNotEmpty()) {
                writer.write(work = member, chapters = chapters.distinctBy { it.path }, fetchedAt = fetchedAt)
            }
        }

        val combined = combineStored(work.id)

        if (combined.isEmpty()) {
            fetch.error?.let { error -> throw error }
            error("No chapters found")
        }

        // A chapter another member now stands for leaves the list; what was read of it stays read.
        val readNumbers = progress.readIn(work)
        val result = writer.write(work = work, chapters = combined, fetchedAt = fetchedAt)

        // As J2K's refresh, a chapter read in any member is read in the merge, so merging loses no progress.
        progress.importInto(merge = work, readBefore = readNumbers)

        return MergedRefresh(chapters = combined, result = result)
    }

    private fun combineStored(mergeId: Long): List<SourceChapter> {
        val members =
            queries.mergedMembers(mergeId).executeAsList().mapNotNull { row ->
                val key = WorkKey(sourceId = row.member_source_id, path = row.member_path)
                val member = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                member?.let { work ->
                    MergeMemberChapters(
                        memberKey = key,
                        priority = row.priority.toInt(),
                        sourceName = sources.sourceName(key.sourceId),
                        // Lists stored before their numbers were read from the names.
                        chapters = storedChapters(work.id).numbered(work.title),
                    )
                }
            }

        return MergedChapters.merge(members)
    }

    private fun storedChapters(workId: Long): List<SourceChapter> =
        queries.chapters(workId).executeAsList().map { row ->
            SourceChapter(
                path = row.path,
                title = row.title,
                chapterNumber = row.chapter_number,
                dateUpload = row.date_upload,
                scanlator = row.scanlator,
                memo = row.memo,
            )
        }

    private data class MemberFetch(
        val chapters: List<Pair<WorkKey, List<SourceChapter>>>,
        val error: Throwable?,
    )

    private companion object {
        const val MAX_PARALLEL_MEMBERS = 3
    }
}
