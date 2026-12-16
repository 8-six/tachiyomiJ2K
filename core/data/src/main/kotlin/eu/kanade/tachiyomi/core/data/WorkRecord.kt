package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.Work

data class WorkRecord(
    val work: Work,
    val metadata: WorkMetadata = WorkMetadata(),
    val categoryKeys: List<CategoryKey> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val history: List<HistoryRecord> = emptyList(),
    val tracking: List<TrackingRecord> = emptyList(),
    val customInfo: WorkCustomInfo? = null,
    val chapterDetails: List<ChapterRecord> = emptyList(),
    val highlights: List<HighlightRecord> = emptyList(),
    val mergedMembers: List<MergedMemberRecord> = emptyList(),
)
