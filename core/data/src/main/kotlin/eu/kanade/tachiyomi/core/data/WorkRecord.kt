package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.Work

data class WorkRecord(
    val work: Work,
    val metadata: WorkMetadata = WorkMetadata(),
    val categoryKeys: List<CategoryKey> = emptyList(),
    /** Manual positions keyed by category; a missing key means no manual position. */
    val categoryPositions: Map<CategoryKey, Int> = emptyMap(),
    val chapters: List<Chapter> = emptyList(),
    val history: List<HistoryRecord> = emptyList(),
    val tracking: List<TrackingRecord> = emptyList(),
    val customInfo: WorkCustomInfo? = null,
    val chapterDetails: List<ChapterRecord> = emptyList(),
    val highlights: List<HighlightRecord> = emptyList(),
    val mergedMembers: List<MergedMemberRecord> = emptyList(),
)
