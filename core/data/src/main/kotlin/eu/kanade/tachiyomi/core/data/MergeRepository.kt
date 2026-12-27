package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.data.merge.MergeUndo
import eu.kanade.tachiyomi.core.data.merge.MergedChapterPath
import eu.kanade.tachiyomi.core.data.merge.MergedReadProgress
import eu.kanade.tachiyomi.core.data.merge.MergedWorkWriter
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class MergeRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries
    private val mergedWorkWriter = MergedWorkWriter(queries)
    private val undo = MergeUndo(queries)
    private val progress = MergedReadProgress(queries)

    /**
     * Merges [otherKey] into [baseKey] in one transaction, as J2K's MergeManager.merge: a merged [baseKey] takes
     * [otherKey] as its last member, any other work is replaced in the library by a new merged work. Returns the merged
     * work's key, or null when either work is not stored or the pair can't be merged (the same work, different kinds,
     * a local work, or a merged work as [otherKey]).
     */
    suspend fun merge(
        baseKey: WorkKey,
        otherKey: WorkKey,
    ): WorkKey? =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val base = queries.workByKey(source_id = baseKey.sourceId, path = baseKey.path).executeAsOneOrNull()
                val other = queries.workByKey(source_id = otherKey.sourceId, path = otherKey.path).executeAsOneOrNull()

                if (base == null || other == null) null else mergedWorkWriter.merge(base = base, other = other)
            }
        }

    suspend fun getMembers(mergeKey: WorkKey): List<MergedMemberRecord> =
        withContext(ioDispatcher) {
            val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()

            if (merge == null) {
                emptyList()
            } else {
                queries.mergedMembers(merge.id).executeAsList().map(::mapMergedMemberRecord)
            }
        }

    /** The merged work's chapter paths, only those from [memberKey] when given; for clearing their downloads. */
    suspend fun chapterPaths(
        mergeKey: WorkKey,
        memberKey: WorkKey? = null,
    ): List<String> =
        withContext(ioDispatcher) {
            val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()
            val paths = merge?.let { work -> queries.chapters(work.id).executeAsList().map { chapter -> chapter.path } }

            paths.orEmpty().filter { path ->
                memberKey == null || MergedChapterPath.decode(path)?.memberKey == memberKey
            }
        }

    /** The chapters of each member, and how many of them no member before it had. */
    suspend fun chapterCounts(mergeKey: WorkKey): Map<WorkKey, MergedChapterCount> =
        withContext(ioDispatcher) {
            val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()

            if (merge == null) {
                emptyMap()
            } else {
                val used =
                    queries
                        .chapters(merge.id)
                        .executeAsList()
                        .groupBy { chapter -> MergedChapterPath.decode(chapter.path)?.memberKey }

                undo.members(merge).associate { member ->
                    val key = WorkKey(sourceId = member.source_id, path = member.path)
                    val stored = queries.chapters(member.id).executeAsList().size

                    val shown = used[key].orEmpty()
                    val numbers = shown.mapNotNull { chapter -> chapter.chapter_number?.takeIf { it >= 0 } }

                    key to MergedChapterCount(stored = stored, used = shown.size, usedNumbers = numbers.toSet())
                }
            }
        }

    suspend fun saveMember(
        mergeKey: WorkKey,
        member: MergedMemberRecord,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()
                val memberWork =
                    queries
                        .workByKey(source_id = member.memberKey.sourceId, path = member.memberKey.path)
                        .executeAsOneOrNull()

                if (merge == null || memberWork == null || merge.id == memberWork.id) {
                    false
                } else {
                    val existing =
                        queries
                            .mergedMemberByKey(merge_id = merge.id, work_id = memberWork.id)
                            .executeAsOneOrNull()

                    if (existing == null) {
                        queries.insertMergedMember(
                            merge_id = merge.id,
                            work_id = memberWork.id,
                            priority = member.priority.toLong(),
                            is_info = member.isInfo,
                            get_chapter_updates = member.getChapterUpdates,
                        )
                    } else {
                        queries.updateMergedMember(
                            priority = member.priority.toLong(),
                            is_info = member.isInfo,
                            get_chapter_updates = member.getChapterUpdates,
                            merge_id = merge.id,
                            work_id = memberWork.id,
                        )
                    }

                    true
                }
            }
        }

    suspend fun replaceMembers(
        mergeKey: WorkKey,
        members: List<MergedMemberRecord>,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()

                if (merge == null) {
                    false
                } else {
                    val memberKeys = members.map { member -> member.memberKey }
                    val hasUniqueMembers = memberKeys.distinct().size == memberKeys.size
                    val resolved =
                        members.map { member ->
                            member to
                                queries
                                    .workByKey(source_id = member.memberKey.sourceId, path = member.memberKey.path)
                                    .executeAsOneOrNull()
                        }

                    val isValid =
                        hasUniqueMembers &&
                            resolved.all { (_, memberWork) ->
                                memberWork != null && memberWork.id != merge.id
                            }

                    if (!isValid) {
                        false
                    } else {
                        queries.deleteMergedMembersForMerge(merge.id)

                        for ((member, memberWork) in resolved) {
                            val target =
                                checkNotNull(memberWork) {
                                    "Validated merged member is missing: ${member.memberKey}"
                                }

                            queries.insertMergedMember(
                                merge_id = merge.id,
                                work_id = target.id,
                                priority = member.priority.toLong(),
                                is_info = member.isInfo,
                                get_chapter_updates = member.getChapterUpdates,
                            )
                        }

                        true
                    }
                }
            }
        }

    suspend fun deleteMember(
        mergeKey: WorkKey,
        memberKey: WorkKey,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()
                val memberWork =
                    queries
                        .workByKey(source_id = memberKey.sourceId, path = memberKey.path)
                        .executeAsOneOrNull()
                val existing =
                    if (merge != null && memberWork != null) {
                        queries
                            .mergedMemberByKey(merge_id = merge.id, work_id = memberWork.id)
                            .executeAsOneOrNull()
                    } else {
                        null
                    }

                if (merge == null || memberWork == null || existing == null) {
                    false
                } else {
                    val isInfoLeaving =
                        queries.mergedMembers(merge.id).executeAsList().any { row ->
                            row.id == existing && row.is_info
                        }

                    queries.deleteMergedMember(merge_id = merge.id, work_id = memberWork.id)

                    if (isInfoLeaving) passInfoOn(merge.id)
                    deleteMergedChaptersOf(mergeId = merge.id, memberKey = memberKey)
                    undo.deleteIfOrphan(memberWork)
                    true
                }
            }
        }

    /**
     * Deletes a merged work with its chapters and history, and the member works that only lived for it. Members
     * still in the library or in another merge stay. Returns false when [mergeKey] is not stored.
     */
    suspend fun deleteMerge(mergeKey: WorkKey): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()

                merge?.let { work -> undo.deleteMerge(work) } != null
            }
        }

    /**
     * J2K's MergeManager.unmerge: the info member takes the merged work's place in the library (favourite, categories
     * and tracking it lacks), then the merge is deleted as [deleteMerge] does. [isKeepingAll] puts every other member
     * back beside it, in the same categories. Returns the info member's key, or null when [mergeKey] is not stored or
     * has no members.
     */
    suspend fun unmerge(
        mergeKey: WorkKey,
        isKeepingAll: Boolean = false,
    ): WorkKey? =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()
                val primary = merge?.let(undo::restorePrimary)

                if (merge != null && primary != null) {
                    val others =
                        if (isKeepingAll) undo.restoreOthers(merge = merge, primary = primary) else emptyList()

                    for (member in others + primary) progress.exportTo(merge = merge, member = member)
                    undo.deleteMerge(merge = merge, keptId = primary.id)
                }

                primary?.let { work -> WorkKey(sourceId = work.source_id, path = work.path) }
            }
        }

    // J2K hands the info role to the member checked first when the info member leaves.
    private fun passInfoOn(mergeId: Long) {
        val first = queries.mergedMembers(mergeId).executeAsList().firstOrNull() ?: return
        val work = queries.workByKey(source_id = first.member_source_id, path = first.member_path).executeAsOne()

        queries.updateMergedMemberInfo(is_info = true, merge_id = mergeId, work_id = work.id)
    }

    // J2K drops these on the next refresh; dropping them now leaves no chapter pointing at a removed member.
    private fun deleteMergedChaptersOf(
        mergeId: Long,
        memberKey: WorkKey,
    ) {
        queries
            .chapters(mergeId)
            .executeAsList()
            .filter { chapter -> MergedChapterPath.decode(chapter.path)?.memberKey == memberKey }
            .forEach { chapter ->
                queries.deleteHistory(work_id = mergeId, chapter_path = chapter.path)
                queries.deleteChapter(work_id = mergeId, path = chapter.path)
            }
    }
}
