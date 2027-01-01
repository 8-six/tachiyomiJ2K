package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import kotlinx.coroutines.CompletableDeferred

/** A source whose pages the test writes: three results a page, three pages, unless a test changes [pages]. */
internal class FakeSourceCatalog(
    override val name: String = "MangaDex",
    override val hasLatest: Boolean = true,
    private val filters: List<SourceFilter> = emptyList(),
    private val sourceId: Long = SOURCE_ID,
    override val webUrl: String? = "https://mangadex.example",
) : SourceCatalog {
    override val kind: MediaKind = MediaKind.MANGA
    override val isLocal: Boolean = false
    override val isConfigurable: Boolean = true

    /** Every page asked for, in order, with the filters it ran with. */
    val calls = mutableListOf<Call>()

    /** The next calls that throw, as a broken extension or a lost connection would. */
    var failures: Int = 0

    /** What the app's adapter would classify the failures as. */
    var failureIssue: CatalogWebIssue? = null

    /** While set, a page of this section waits for [gate]. */
    var blockedSection: CatalogSection? = null
    val gate = CompletableDeferred<Unit>()

    var pages: (CatalogSection, Int) -> CatalogPage = { section, page -> defaultPage(section, page) }

    override val workUrls: SourceWorkUrls? = webUrl?.let { url -> SourceWorkUrls { item -> url + item.key.path } }

    override fun webIssue(error: Throwable): CatalogWebIssue? = failureIssue

    override suspend fun defaultFilters(): List<SourceFilter> = filters

    override suspend fun page(
        section: CatalogSection,
        page: Int,
        filters: List<SourceFilter>,
    ): CatalogPage {
        calls += Call(section = section, page = page, filters = filters)

        if (section == blockedSection) gate.await()

        if (failures > 0) {
            failures--
            error("HTTP 503")
        }

        return pages(section, page)
    }

    fun item(path: String): CatalogItem =
        CatalogItem(
            key = WorkKey(sourceId = sourceId, path = path),
            title = path.removePrefix("/"),
            kind = kind,
            thumbnailUrl = "https://covers.example$path.jpg",
        )

    private fun defaultPage(
        section: CatalogSection,
        page: Int,
    ): CatalogPage {
        val label =
            when (section) {
                CatalogSection.Popular -> "popular"
                CatalogSection.Latest -> "latest"
                is CatalogSection.Search -> "search-${section.query}"
            }

        return CatalogPage(
            items = (1..PAGE_SIZE).map { index -> item("/$label-$page-$index") },
            hasMore = page < LAST_PAGE,
        )
    }

    data class Call(
        val section: CatalogSection,
        val page: Int,
        val filters: List<SourceFilter>,
    )

    companion object {
        const val SOURCE_ID = 7L
        const val PAGE_SIZE = 3
        const val LAST_PAGE = 3
    }
}
