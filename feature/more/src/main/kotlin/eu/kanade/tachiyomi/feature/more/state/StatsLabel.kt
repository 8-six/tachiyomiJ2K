package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.domain.MediaKind

/** What a chart slice stands for; the screen turns it into text. */
sealed interface StatsLabel {
    /** A publishing status code, as sources report it (0 unknown to 6 on hiatus). */
    data class Status(
        val code: Int,
    ) : StatsLabel

    data class Kind(
        val kind: MediaKind,
    ) : StatsLabel

    /** A source or tracker name, or its id when the app doesn't know the name. */
    data class Named(
        val name: String,
    ) : StatsLabel
}
