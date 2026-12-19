package eu.kanade.tachiyomi.core.data.stats

/** A library category; [DEFAULT_ID] stands for the works in no category, as J2K's Default. */
data class StatsCategory(
    val id: Long,
    val name: String,
) {
    companion object {
        const val DEFAULT_ID = 0L
    }
}
