package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import java.util.Locale

// J2K's `publishResults` order: rows with results first, then pinned sources, then rows by when their results came,
// then by name and language.
private val rowOrder =
    compareBy<GlobalSearchRow>(
        { row -> !row.hasResults },
        { row -> !row.isPinned },
        { row -> (row.status as? GlobalSearchRowStatus.Results)?.arrival ?: 0 },
        { row -> "${row.source.name.lowercase(Locale.ROOT)} (${row.source.language})" },
    )

/** Puts [result] in its source's row and orders the rows again; a result of a source no longer asked is dropped. */
internal fun List<GlobalSearchRow>.withResult(
    result: GlobalSearchResult,
    libraryKeys: Set<WorkKey>,
): List<GlobalSearchRow> {
    val arrival = count { row -> row.hasResults } + 1
    val status =
        when (val outcome = result.outcome) {
            is GlobalSearchOutcome.Found -> {
                if (outcome.items.isEmpty()) {
                    GlobalSearchRowStatus.Empty
                } else {
                    GlobalSearchRowStatus.Results(
                        entries =
                            outcome.items.map { item ->
                                CatalogEntry(item = item, isInLibrary = item.key in libraryKeys)
                            },
                        arrival = arrival,
                    )
                }
            }

            is GlobalSearchOutcome.Failed -> {
                GlobalSearchRowStatus.Failed(message = outcome.message, webIssue = outcome.webIssue)
            }

            GlobalSearchOutcome.Skipped -> {
                GlobalSearchRowStatus.Skipped
            }
        }

    return map { row ->
        if (row.source.id == result.sourceId) row.copy(status = status, filterResult = result.filterResult) else row
    }.sortedWith(rowOrder)
}

/** Marks the covers of library works, as the library changes. */
internal fun List<GlobalSearchRow>.withLibrary(libraryKeys: Set<WorkKey>): List<GlobalSearchRow> =
    map { row ->
        val status = row.status

        if (status is GlobalSearchRowStatus.Results) {
            val entries = status.entries.map { entry -> entry.copy(isInLibrary = entry.item.key in libraryKeys) }

            row.copy(status = status.copy(entries = entries))
        } else {
            row
        }
    }
