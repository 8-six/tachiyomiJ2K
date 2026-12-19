package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.SourceChapter

/** The chapters one member brings to a merge, newest first as stored. */
data class MergeMemberChapters(
    val memberKey: WorkKey,
    val priority: Int,
    val sourceName: String?,
    val chapters: List<SourceChapter>,
)
