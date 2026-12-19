package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsStat

/** J2K's filter chips, each tied to the stat it would hide when shown. */
enum class StatsFilterKind(
    val stat: StatsStat,
) {
    SERIES_TYPE(StatsStat.SERIES_TYPE),
    STATUS(StatsStat.STATUS),
    LANGUAGE(StatsStat.LANGUAGE),
    SOURCE(StatsStat.SOURCE),
    CATEGORY(StatsStat.CATEGORY),
}
