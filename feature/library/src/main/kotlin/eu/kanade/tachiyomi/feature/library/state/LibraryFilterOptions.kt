package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.SeriesType

private val filterableSeriesTypes = listOf(SeriesType.MANGA, SeriesType.MANHWA, SeriesType.MANHUA, SeriesType.COMIC)

@Immutable
data class LibraryFilterOptions(
    val sources: List<LibrarySourceOption> = emptyList(),
    val tags: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val seriesTypes: List<SeriesType> = listOf(SeriesType.MANGA),
    /** The series types the search builder names: exactly those the library has. */
    val searchTypes: List<SeriesType> = emptyList(),
    val earliestDateAdded: Long? = null,
)

/** Manga is always offered; the other types only when the library has a work of that type. */
internal fun availableSeriesTypes(entries: List<LibraryEntry>): List<SeriesType> {
    val present =
        entries.mapNotNullTo(mutableSetOf()) { entry ->
            val type = entry.details.publication.seriesType

            if (type == SeriesType.WEBTOON) SeriesType.MANHWA else type
        }

    return filterableSeriesTypes.filter { type -> type == SeriesType.MANGA || type in present }
}
