package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.MergedMemberRecord

internal fun mapLegacyMergedMembers(
    rows: List<LegacyRow>,
    accumulator: LegacyImportAccumulator,
) {
    for (row in rows) {
        val legacyId = row.requireLong("_id")
        val mergeId = row.requireLong("merge_id")
        val memberId = row.requireLong("manga_id")
        val merge = accumulator.worksByLegacyId[mergeId]
        val member = accumulator.worksByLegacyId[memberId]
        val location =
            if (merge == null) {
                "merged_manga $legacyId"
            } else {
                "work ${merge.work.key.sourceId}:${merge.work.key.path} merge $legacyId"
            }

        val priority = row.requireInt("priority")
        val isInfo = row.requireBoolean("is_info_manga")
        val hasChapterUpdates = row.requireBoolean("get_chapter_updates")
        val reason =
            when {
                merge == null -> "orphan merged member for missing merge work $mergeId"
                member == null -> "orphan merged member for missing member work $memberId"
                mergeId == memberId -> "self merged member"
                member.work.key in merge.mergedMemberKeys -> "duplicate merged member"
                else -> null
            }

        if (reason != null) {
            accumulator.issue(location = location, reason = reason)
        } else {
            val mergeEntry = checkNotNull(merge)
            val memberEntry = checkNotNull(member)

            mergeEntry.mergedMembers +=
                MergedMemberRecord(
                    memberKey = memberEntry.work.key,
                    priority = priority,
                    isInfo = isInfo,
                    getChapterUpdates = hasChapterUpdates,
                )
            mergeEntry.mergedMemberKeys += memberEntry.work.key
        }
    }
}
