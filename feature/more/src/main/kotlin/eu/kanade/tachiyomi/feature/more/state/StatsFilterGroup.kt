package eu.kanade.tachiyomi.feature.more.state

/** One filter chip of the detailed statistics and the values it offers. */
data class StatsFilterGroup(
    val kind: StatsFilterKind,
    val choices: List<StatsFilterChoice>,
) {
    val isActive: Boolean
        get() = choices.any { choice -> choice.isSelected }
}
