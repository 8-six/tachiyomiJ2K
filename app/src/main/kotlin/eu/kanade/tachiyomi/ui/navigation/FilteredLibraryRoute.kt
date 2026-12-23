package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
import kotlinx.serialization.Serializable

/** J2K's filtered library under [title]; the other fields are [LibraryScope]'s, in a form the back stack saves. */
@Serializable
data class FilteredLibraryRoute(
    val title: String,
    val query: String = "",
    val statuses: Set<PublicationStatus> = emptySet(),
    val seriesTypes: Set<SeriesType> = emptySet(),
    val sourceIds: Set<Long> = emptySet(),
    val languageTags: Set<String> = emptySet(),
    val categoryIds: Set<Long> = emptySet(),
    val tags: List<String> = emptyList(),
    val tracked: FilterState = FilterState.IGNORE,
    val trackerId: Long? = null,
    val score: Int? = null,
    val startYear: Int? = null,
    val minChapters: Int? = null,
    val maxChapters: Int? = null,
) : NavKey {
    constructor(title: String, scope: LibraryScope) : this(
        title = title,
        statuses = scope.statuses,
        seriesTypes = scope.seriesTypes,
        sourceIds = scope.sourceIds,
        languageTags = scope.languageTags,
        categoryIds = scope.categoryIds,
        tags = scope.tags,
        tracked = scope.tracked,
        trackerId = scope.trackerId,
        score = scope.score,
        startYear = scope.startYear,
        minChapters = scope.chapters?.first,
        maxChapters = scope.chapters?.last,
    )

    fun toScope(): LibraryScope =
        LibraryScope(
            statuses = statuses,
            seriesTypes = seriesTypes,
            sourceIds = sourceIds,
            languageTags = languageTags,
            categoryIds = categoryIds,
            tags = tags,
            tracked = tracked,
            trackerId = trackerId,
            score = score,
            startYear = startYear,
            chapters = minChapters?.let { first -> first..(maxChapters ?: Int.MAX_VALUE) },
        )
}

internal fun List<NavKey>.isOpenedFromFilteredLibrary(route: NavKey): Boolean =
    getOrNull(lastIndexOf(route) - 1) is FilteredLibraryRoute
