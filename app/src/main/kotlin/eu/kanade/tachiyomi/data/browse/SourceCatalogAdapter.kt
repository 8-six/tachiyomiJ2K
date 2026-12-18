package eu.kanade.tachiyomi.data.browse

import android.util.Log
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.library.update.toUpdateDetails
import eu.kanade.tachiyomi.data.reader.callSource
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.feature.browse.state.SourceCatalog
import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** One installed source, an LNReader plugin or Local, read on [ioDispatcher] as J2K's BrowseSourcePager does. */
internal class SourceCatalogAdapter(
    private val source: Source,
    override val isConfigurable: Boolean,
    private val ioDispatcher: CoroutineDispatcher,
) : SourceCatalog {
    override val name: String = source.name

    override val kind: MediaKind = if (source is NovelTextSource) MediaKind.NOVEL else MediaKind.MANGA

    override val hasLatest: Boolean = source.supportsLatest

    override val isLocal: Boolean = source.id == LocalSource.ID

    override suspend fun defaultFilters(): List<SourceFilter> =
        withContext(ioDispatcher) {
            callSource { source.getFilterList().toSourceFilters() }.getOrElse { error ->
                Log.w(TAG, "Filters of source ${source.id} failed", error)
                emptyList()
            }
        }

    override suspend fun page(
        section: CatalogSection,
        page: Int,
        filters: List<SourceFilter>,
    ): CatalogPage =
        withContext(ioDispatcher) {
            val result =
                when (section) {
                    CatalogSection.Popular -> {
                        source.getPopularManga(page)
                    }

                    CatalogSection.Latest -> {
                        source.getLatestUpdates(page)
                    }

                    is CatalogSection.Search -> {
                        source.getSearchManga(
                            page = page,
                            query = section.query,
                            filters = source.getFilterList().applied(filters),
                        )
                    }
                }

            result.toCatalogPage()
        }

    private fun MangasPage.toCatalogPage(): CatalogPage =
        CatalogPage(
            // Sources repeat an entry across pages now and then; one key per page keeps the grid's keys unique.
            items = mangas.distinctBy { manga -> manga.url }.map { manga -> manga.toCatalogItem() },
            hasMore = hasNextPage,
        )

    private fun SManga.toCatalogItem(): CatalogItem {
        val details = toUpdateDetails()

        return CatalogItem(
            key = WorkKey(sourceId = source.id, path = url),
            title = details.title,
            kind = itemKind(this),
            author = details.author,
            artist = details.artist,
            description = details.description,
            genres = details.genres,
            thumbnailUrl = details.thumbnailUrl,
        )
    }

    // Local is one source for comics and books: a folder of EPUB books is a novel, so it opens in the novel reader
    // and keeps text offsets. The catalog's own kind stays manga, as J2K lists Local with the manga sources.
    private fun itemKind(manga: SManga): MediaKind =
        if ((source as? LocalSource)?.isNovel(manga) == true) MediaKind.NOVEL else kind

    private companion object {
        const val TAG = "SourceCatalog"
    }
}
