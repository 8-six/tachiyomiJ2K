package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.MergedMemberRecord
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey

internal class LegacyWorkEntry(
    val legacyId: Long,
    val work: Work,
    val metadata: WorkMetadata,
) {
    val categoryKeys: MutableList<CategoryKey> = mutableListOf()
    val categoryPositions: MutableMap<CategoryKey, Int> = mutableMapOf()
    val chapters: MutableList<Chapter> = mutableListOf()
    val chapterDetails: MutableList<ChapterRecord> = mutableListOf()
    val chapterPaths: MutableSet<String> = mutableSetOf()
    val history: MutableList<HistoryRecord> = mutableListOf()
    val historyPaths: MutableSet<String> = mutableSetOf()
    val tracking: MutableList<TrackingRecord> = mutableListOf()
    val trackingSyncIds: MutableSet<Int> = mutableSetOf()
    val highlights: MutableList<HighlightRecord> = mutableListOf()
    val highlightKeys: MutableSet<Triple<String, Int, Int>> = mutableSetOf()
    val mergedMembers: MutableList<MergedMemberRecord> = mutableListOf()
    val mergedMemberKeys: MutableSet<WorkKey> = mutableSetOf()

    fun toRecord(): WorkRecord =
        WorkRecord(
            work = work,
            metadata = metadata,
            categoryKeys = categoryKeys.toList(),
            categoryPositions = categoryPositions.toMap(),
            chapters = chapters.toList(),
            history = history.toList(),
            tracking = tracking.toList(),
            chapterDetails = chapterDetails.toList(),
            highlights = highlights.toList(),
            mergedMembers = mergedMembers.toList(),
        )
}
