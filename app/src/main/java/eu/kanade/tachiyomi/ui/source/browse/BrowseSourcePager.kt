package eu.kanade.tachiyomi.ui.source.browse

import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage

open class BrowseSourcePager(
    val source: CatalogueSource,
    val query: String,
    val filters: FilterList,
) : Pager() {
    override suspend fun requestNextPage() {
        val page = currentPage

        val mangasPage =
            if (query.isBlank() && filters.isEmpty()) {
                source.getPopularManga(page)
            } else {
                source.getSearchManga(page, query, filters)
            }

        if (mangasPage.mangas.isNotEmpty()) {
            onPageReceived(mangasPage)
        } else if (page > 1) {
            // 8SIX: an empty later page ends the list (LNReader plugins cannot tell the last page in advance)
            onPageReceived(MangasPage(emptyList(), false))
        } else {
            throw NoResultsException()
        }
    }
}
