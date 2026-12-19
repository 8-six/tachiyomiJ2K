package eu.kanade.tachiyomi.feature.more.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.SeriesType

/** What a chart slice or a statistics row stands for; the screen turns it into text. */
sealed interface StatsLabel {
    /** A publishing status code, as sources report it (0 unknown to 6 on hiatus). */
    data class Status(
        val code: Int,
    ) : StatsLabel

    data class Kind(
        val kind: MediaKind,
    ) : StatsLabel

    /** Manga, manhwa, manhua, comic or webtoon, as the library tells them apart. */
    data class Series(
        val type: SeriesType,
    ) : StatsLabel

    /** A language tag, named in the reader's language. */
    data class Language(
        val tag: String,
    ) : StatsLabel

    /** A fixed name of this module, like Not rated. */
    data class Resource(
        @param:StringRes val id: Int,
    ) : StatsLabel

    /** A source, tracker, category, tag or title, or an id when the app doesn't know the name. */
    data class Named(
        val name: String,
    ) : StatsLabel
}
