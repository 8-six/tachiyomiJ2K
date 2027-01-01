package eu.kanade.tachiyomi.data.entry

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.feature.browse.state.SourceCatalogs
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionSearch
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionTarget

/** J2K's suggestions search: the first page of the work's own source, with its default filters. */
@Inject
@ContributesBinding(AppScope::class)
class SourceEntrySuggestionSearch(
    private val catalogs: SourceCatalogs,
    private val network: DownloadNetworkStatus,
) : EntrySuggestionSearch {
    override suspend fun search(
        sourceId: Long,
        query: String,
    ): List<EntrySuggestion>? {
        // J2K searches no suggestions for the local source.
        val catalog = catalogs.catalog(sourceId)?.takeUnless { found -> found.isLocal } ?: return null

        return catalog
            .page(section = CatalogSection.Search(query), page = 1, filters = emptyList())
            .items
            .map { item ->
                EntrySuggestion(
                    title = item.title,
                    target = EntrySuggestionTarget.Work(key = item.key, kind = item.kind),
                    thumbnailUrl = item.thumbnailUrl,
                    memo = item.memo,
                )
            }
    }

    override fun isNetworkAllowed(isUnmeteredOnly: Boolean): Boolean = network.isAllowed(onlyOverWifi = isUnmeteredOnly)
}
