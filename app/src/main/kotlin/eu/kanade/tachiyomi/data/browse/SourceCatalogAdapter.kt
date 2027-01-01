package eu.kanade.tachiyomi.data.browse

import android.util.Log
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.library.update.toUpdateDetails
import eu.kanade.tachiyomi.data.reader.callSource
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.extension.memoOf
import eu.kanade.tachiyomi.extension.novel.NovelPluginSource
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.feature.browse.state.SourceCatalog
import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.feature.browse.state.SourceWorkUrls
import eu.kanade.tachiyomi.network.WebAccessIssue
import eu.kanade.tachiyomi.novel.plugins.NovelPluginException
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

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

    override val webUrl: String? = sourceWebUrl(source)

    // As the details screen asks for them; an extension can throw anything while it builds an address.
    override val workUrls: SourceWorkUrls? =
        (source as? HttpSource)?.let { online ->
            SourceWorkUrls { item ->
                withContext(ioDispatcher) {
                    callSource { online.getMangaUrl(item.toSourceEntry()) }
                        .onFailure { error -> Log.w(TAG, "No web address from source ${source.id}", error) }
                        .getOrNull()
                        ?.takeIf { url -> url.isNotBlank() }
                }
            }
        }

    override fun webIssue(error: Throwable): CatalogWebIssue? = catalogWebIssue(error)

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
            extensionCall { fetch(section = section, page = page, filters = filters) }.toCatalogPage()
        }

    private suspend fun fetch(
        section: CatalogSection,
        page: Int,
        filters: List<SourceFilter>,
    ): MangasPage =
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
            memo = details.memo,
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

// Sources read the title or the cover to build an address, and some find it only in their memo.
private fun CatalogItem.toSourceEntry(): SManga {
    val manga = SManga.create()

    manga.url = key.path
    manga.title = title
    manga.author = author
    manga.artist = artist
    manga.description = description
    manga.thumbnail_url = thumbnailUrl
    manga.memo = memoOf(memo)

    return manga
}

/** J2K's Open in WebView address: an extension's base URL or a plugin's site; Local has none. */
internal fun sourceWebUrl(source: Source): String? =
    when (source) {
        is HttpSource -> source.baseUrl
        is NovelPluginSource -> source.site
        else -> null
    }?.takeIf { url -> url.startsWith("http://") || url.startsWith("https://") }

/** What is behind a failed call, as the browse and details screens name it; a plugin reports its HTTP status apart. */
internal fun catalogWebIssue(error: Throwable): CatalogWebIssue? =
    when (WebAccessIssue.from(error) ?: pluginIssue(error)) {
        WebAccessIssue.CLOUDFLARE -> CatalogWebIssue.CLOUDFLARE
        WebAccessIssue.LOGIN -> CatalogWebIssue.LOGIN
        null -> CatalogWebIssue.NETWORK.takeIf { causes(error).any(::isConnectionFailure) }
    }

private fun pluginIssue(error: Throwable): WebAccessIssue? =
    causes(error).firstNotNullOfOrNull { cause ->
        (cause as? NovelPluginException)?.status?.let(WebAccessIssue::ofStatus)
    }

// Not every IOException: extensions throw plain ones with a message of their own for the user.
private fun isConnectionFailure(error: Throwable): Boolean =
    error is UnknownHostException || error is SocketException || error is SocketTimeoutException

private fun causes(error: Throwable): Sequence<Throwable> =
    generateSequence(error) { it.cause?.takeIf { cause -> cause !== it } }.take(MAX_CAUSE_DEPTH)

private const val MAX_CAUSE_DEPTH = 8
