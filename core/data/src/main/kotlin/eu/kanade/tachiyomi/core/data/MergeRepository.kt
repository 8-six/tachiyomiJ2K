package eu.kanade.tachiyomi.core.data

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

    suspend fun getMembers(mergeKey: WorkKey): List<MergedMemberRecord> =
        withContext(ioDispatcher) {
            val merge = queries.workByKey(source_id = mergeKey.sourceId, path = mergeKey.path).executeAsOneOrNull()

            if (merge == null) {
                emptyList()
            } else {
                queries.mergedMembers(merge.id).executeAsList().map(::mapMergedMemberRecord)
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
                    queries.deleteMergedMember(merge_id = merge.id, work_id = memberWork.id)
                    true
                }
            }
        }
}
