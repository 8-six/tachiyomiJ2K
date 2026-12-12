package eu.kanade.tachiyomi.ui.manga

import android.app.Application
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import eu.davidea.flexibleadapter.FlexibleAdapter
import eu.davidea.flexibleadapter.items.IFlexible
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.data.track.TrackMetadataSync
import eu.kanade.tachiyomi.databinding.SuggestionsControllerBinding
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.LocalSource
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.source.online.all.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.ui.base.controller.BaseController
import eu.kanade.tachiyomi.ui.source.browse.BrowseSourceItem
import eu.kanade.tachiyomi.ui.source.browse.BrowseSourceListHolder
import eu.kanade.tachiyomi.ui.source.globalsearch.GlobalSearchCardAdapter
import eu.kanade.tachiyomi.ui.source.globalsearch.GlobalSearchController
import eu.kanade.tachiyomi.util.system.launchUI
import eu.kanade.tachiyomi.util.system.withIOContext
import eu.kanade.tachiyomi.util.view.GroupedRowDivider
import eu.kanade.tachiyomi.util.view.inflate
import eu.kanade.tachiyomi.util.view.scrollViewWith
import eu.kanade.tachiyomi.util.view.withFadeTransaction
import eu.kanade.tachiyomi.widget.AutofitRecyclerView
import eu.kanade.tachiyomi.widget.LinearLayoutManagerAccurateOffset
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import uy.kohesive.injekt.injectLazy

// 8SIX -->

/**
 * Related manga of a series, opened from the arrow of the suggestions row on the manga page. Laid out like global
 * search: a row of the manga's own source's results and one row per tracker with its recommendations, each loading
 * on its own. A row's arrow opens all of it in the same grid (or list) as a source's search results.
 */
class SuggestionsController(
    bundle: Bundle,
) : BaseController<SuggestionsControllerBinding>(bundle),
    FlexibleAdapter.OnItemClickListener,
    GlobalSearchCardAdapter.OnMangaClickListener {
    /** The rows of a manga: its source's results and each tracker's recommendations. */
    constructor(mangaId: Long, mangaTitle: String) : this(
        Bundle().apply {
            putLong(MANGA_ID, mangaId)
            putString(MANGA_TITLE, mangaTitle)
        },
    )

    /** The grid of one row. */
    constructor(suggestions: List<Manga>, mangaTitle: String, rowTitle: String? = null) : this(
        Bundle().apply {
            val (fromTrackers, fromSource) = suggestions.partition { it.source == MangaDetailsPresenter.TRACKER_SUGGESTION_SOURCE }
            putLongArray(MANGA_IDS, fromSource.mapNotNull { it.id }.toLongArray())
            // A tracker's recommendations aren't in the database, so they're passed whole
            putStringArray(TRACKER_URLS, fromTrackers.map { it.url }.toTypedArray())
            putStringArray(TRACKER_TITLES, fromTrackers.map { it.title }.toTypedArray())
            putStringArray(TRACKER_THUMBNAILS, fromTrackers.map { it.thumbnail_url.orEmpty() }.toTypedArray())
            putString(MANGA_TITLE, mangaTitle)
            putString(ROW_TITLE, rowTitle)
        },
    )

    private val isRows get() = args.containsKey(MANGA_ID)

    /** The rows, kept while the screen lives so returning to it doesn't load them again. */
    private var rows: List<SuggestionsRowItem> = emptyList()

    private val db: DatabaseHelper by injectLazy()
    private val preferences: PreferencesHelper by injectLazy()

    private var adapter: FlexibleAdapter<IFlexible<*>>? = null

    override fun getTitle(): String? = args.getString(ROW_TITLE) ?: resources?.getString(R.string.suggestions)

    override fun createBinding(inflater: LayoutInflater) = SuggestionsControllerBinding.inflate(inflater)

    override fun onViewCreated(view: View) {
        super.onViewCreated(view)
        val adapter = FlexibleAdapter<IFlexible<*>>(null, this)
        this.adapter = adapter
        val recycler =
            if (isRows) {
                RecyclerView(view.context).apply { layoutManager = LinearLayoutManagerAccurateOffset(context) }
            } else if (preferences.browseAsList().get()) {
                RecyclerView(view.context).apply {
                    layoutManager = LinearLayoutManagerAccurateOffset(context)
                    addItemDecoration(GroupedRowDivider(context, isGroupedRow = { it is BrowseSourceListHolder }))
                }
            } else {
                (binding.suggestionsContainer.inflate(R.layout.manga_recycler_autofit) as AutofitRecyclerView).apply {
                    setGridSize(preferences)
                    (layoutManager as GridLayoutManager).spanSizeLookup =
                        object : GridLayoutManager.SpanSizeLookup() {
                            override fun getSpanSize(position: Int) = 1
                        }
                }
            }
        recycler.id = R.id.recycler
        recycler.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        recycler.clipToPadding = false
        recycler.setHasFixedSize(true)
        recycler.adapter = adapter
        binding.suggestionsContainer.addView(recycler, 0)
        scrollViewWith(recycler, padBottom = true)
        if (isRows) loadRows()
    }

    /** Every row shows at once, loading; each fills in as its source or tracker answers. */
    private fun loadRows() {
        // Kept when the view is only recreated; loaded again (mostly from the cache) if it was left halfway
        if (rows.isNotEmpty() && rows.all { it.results != null }) {
            adapter?.updateDataSet(rows)
            return
        }
        val mangaId = args.getLong(MANGA_ID)
        viewScope.launchUI {
            val context = Injekt.get<Application>()
            val manga = withIOContext { db.getManga(mangaId).executeAsBlocking() } ?: return@launchUI
            val source = Injekt.get<SourceManager>().get(manga.source)
            val catalogue = (source as? CatalogueSource)?.takeIf { source !is LocalSource && source.id != MERGED_SOURCE_ID }
            val trackers = withIOContext { TrackMetadataSync().recommendationSources(manga) }

            // Each row: its key, title, subtitle and how to load it; cached like the manga page's row
            class Pending(
                val item: SuggestionsRowItem,
                val load: suspend () -> List<Manga>,
            )
            val pending =
                listOfNotNull(
                    catalogue?.let { catalogue ->
                        Pending(
                            SuggestionsRowItem(
                                -1,
                                catalogue.name,
                                context.getString(R.string.suggestions_from_source),
                                this@SuggestionsController,
                            ),
                        ) {
                            cached(SuggestionsCache.key(mangaId, false)) { SuggestionsLoader.fromSource(manga, catalogue) }
                                .map { SuggestionsLoader.sourceManga(db, it, catalogue.id) }
                        }
                    },
                ) +
                    trackers.map { (track, service) ->
                        Pending(
                            SuggestionsRowItem(
                                service.id.toLong(),
                                context.getString(service.nameRes()),
                                context.getString(R.string.suggestions_from_tracker),
                                this@SuggestionsController,
                            ),
                        ) {
                            cached("${mangaId}_tracker_${service.id}") { SuggestionsLoader.fromTracker(manga, track, service) }
                                .map(SuggestionsLoader::trackerManga)
                        }
                    }
            rows = pending.map { it.item }
            adapter?.updateDataSet(rows)
            if (rows.isEmpty()) {
                binding.emptyView.show(R.drawable.ic_browse_off_24dp, R.string.related_manga_none)
                return@launchUI
            }
            pending
                .map { row ->
                    async {
                        val results = withIOContext { row.load() }
                        row.item.results = results
                        adapter?.let { adapter ->
                            adapter.getGlobalPositionOf(row.item).takeIf { it >= 0 }?.let(adapter::notifyItemChanged)
                        }
                    }
                }.awaitAll()
        }
    }

    private suspend fun cached(
        key: String,
        load: suspend () -> List<SuggestionsCache.Entry>,
    ): List<SuggestionsCache.Entry> {
        val context = Injekt.get<Application>()
        SuggestionsCache.read(context, key)?.let { return it.entries }
        val entries = load()
        // An empty answer may be a passing error: kept only when something was found
        if (entries.isNotEmpty()) {
            SuggestionsCache.write(
                context,
                key,
                SuggestionsCache.Result(fromTrackers = key.contains("tracker"), entries = entries),
            )
        }
        return entries
    }

    /** Opens all of a row in the grid. */
    fun onRowClick(row: SuggestionsRowItem) {
        val results = row.results?.takeIf { it.isNotEmpty() } ?: return
        router.pushController(SuggestionsController(results, args.getString(MANGA_TITLE).orEmpty(), row.title).withFadeTransaction())
    }

    override fun onMangaClick(manga: Manga) {
        if (manga.source == MangaDetailsPresenter.TRACKER_SUGGESTION_SOURCE) {
            router.pushController(GlobalSearchController(manga.title).withFadeTransaction())
        } else {
            router.pushController(MangaDetailsController(manga, true).withFadeTransaction())
        }
    }

    override fun onMangaLongClick(
        position: Int,
        adapter: GlobalSearchCardAdapter,
    ) {
        adapter.getItem(position)?.manga?.let { onMangaClick(it) }
    }

    // Reloaded each time the screen shows, so "In library" is right after returning from a manga
    override fun onAttach(view: View) {
        super.onAttach(view)
        if (isRows) {
            refreshLibraryState()
            return
        }
        val ids = args.getLongArray(MANGA_IDS) ?: return
        val trackerUrls = args.getStringArray(TRACKER_URLS).orEmpty()
        val trackerTitles = args.getStringArray(TRACKER_TITLES).orEmpty()
        val trackerThumbnails = args.getStringArray(TRACKER_THUMBNAILS).orEmpty()
        viewScope.launchUI {
            val browseAsList = preferences.browseAsList()
            val listType = preferences.libraryLayout()
            val outline = preferences.outlineOnCovers()
            val items =
                withIOContext {
                    val fromTrackers =
                        trackerUrls.indices.map { i ->
                            MangaDetailsPresenter.trackerSuggestionManga(
                                trackerUrls[i],
                                trackerTitles.getOrNull(i).orEmpty(),
                                trackerThumbnails.getOrNull(i)?.ifBlank { null },
                            )
                        }
                    (ids.toList().mapNotNull { db.getManga(it).executeAsBlocking() } + fromTrackers).map {
                        BrowseSourceItem(it, browseAsList, listType, outline)
                    }
                }
            adapter?.updateDataSet(items)
            if (items.isEmpty()) {
                binding.emptyView.show(R.drawable.ic_browse_off_24dp, R.string.related_manga_none)
            } else {
                binding.emptyView.hide()
            }
        }
    }

    /** Re-reads the source row's entries, so "In library" is right after returning from one of them. */
    private fun refreshLibraryState() {
        val row = rows.firstOrNull { it.id == -1L } ?: return
        val results = row.results ?: return
        viewScope.launchUI {
            row.results = withIOContext { results.map { manga -> manga.id?.let { db.getManga(it).executeAsBlocking() } ?: manga } }
            adapter?.let { adapter -> adapter.getGlobalPositionOf(row).takeIf { it >= 0 }?.let(adapter::notifyItemChanged) }
        }
    }

    override fun onDestroyView(view: View) {
        adapter = null
        super.onDestroyView(view)
    }

    override fun onItemClick(
        view: View?,
        position: Int,
    ): Boolean {
        val item = adapter?.getItem(position) as? BrowseSourceItem ?: return false
        onMangaClick(item.manga)
        return false
    }

    private companion object {
        const val MANGA_ID = "manga_id"
        const val MANGA_IDS = "manga_ids"
        const val ROW_TITLE = "row_title"
        const val MANGA_TITLE = "manga_title"
        const val TRACKER_URLS = "tracker_urls"
        const val TRACKER_TITLES = "tracker_titles"
        const val TRACKER_THUMBNAILS = "tracker_thumbnails"
    }
}
// 8SIX <--
