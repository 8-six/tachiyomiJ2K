package eu.kanade.tachiyomi.feature.more.state

data class StatsSlice(
    val label: StatsLabel,
    val works: Long,
    val meanScore: Double? = null,
)
