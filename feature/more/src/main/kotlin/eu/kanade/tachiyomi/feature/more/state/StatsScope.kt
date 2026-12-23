package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsFilter
import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.PublicationStatus

/** The works a group counts: its own value on top of the filter chips, which never narrow the shown stat. */
@Suppress("CyclomaticComplexMethod") // One line for each kind of group.
internal fun StatsKey.toScope(filter: StatsFilter): LibraryScope {
    val scope =
        LibraryScope(
            statuses = filter.statuses.mapTo(mutableSetOf(), ::publicationStatus),
            seriesTypes = filter.seriesTypes,
            sourceIds = filter.sources,
            languageTags = filter.languages,
            categoryIds = filter.categories,
        )

    return when (this) {
        is StatsKey.Series -> {
            scope.copy(seriesTypes = setOf(type))
        }

        is StatsKey.Status -> {
            scope.copy(statuses = setOf(publicationStatus(code)))
        }

        is StatsKey.Source -> {
            scope.copy(sourceIds = setOf(id))
        }

        is StatsKey.Language -> {
            scope.copy(languageTags = setOf(tag.orEmpty()))
        }

        is StatsKey.Category -> {
            scope.copy(categoryIds = setOf(id))
        }

        is StatsKey.Tag -> {
            scope.copy(tags = listOf(name))
        }

        is StatsKey.Score -> {
            scope.copy(score = value ?: LibraryScope.NOT_RATED)
        }

        is StatsKey.StartYear -> {
            scope.copy(startYear = year ?: LibraryScope.NOT_STARTED)
        }

        is StatsKey.Length -> {
            scope.copy(chapters = first..(last ?: Int.MAX_VALUE))
        }

        is StatsKey.Tracker -> {
            scope.copy(
                tracked = if (syncId == null) FilterState.EXCLUDE else FilterState.INCLUDE,
                trackerId = syncId?.toLong(),
            )
        }
    }
}

private fun publicationStatus(code: Int): PublicationStatus =
    PublicationStatus.entries.getOrNull(code) ?: PublicationStatus.UNKNOWN
