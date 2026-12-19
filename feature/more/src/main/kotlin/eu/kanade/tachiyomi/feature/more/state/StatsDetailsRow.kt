package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * One group of the detailed statistics: its series and their mean 10 point score, chapters and time read. For the
 * read duration, one title of the week, where [count] is its chapters read.
 */
data class StatsDetailsRow(
    val label: StatsLabel,
    val count: Int,
    val meanScore: Double? = null,
    val chaptersRead: Int = 0,
    val totalChapters: Int = 0,
    val readDuration: Long = 0L,
    val sublabel: String? = null,
    val workKey: WorkKey? = null,
)
