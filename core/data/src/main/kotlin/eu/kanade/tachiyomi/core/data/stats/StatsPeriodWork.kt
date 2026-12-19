package eu.kanade.tachiyomi.core.data.stats

/** The reading of one work in a period: J2K's read duration per series. Works outside the library count too. */
data class StatsPeriodWork(
    val id: Long,
    val title: String,
    val sourceId: Long,
    val path: String,
    val readDuration: Long,
    val chapters: Int,
)
