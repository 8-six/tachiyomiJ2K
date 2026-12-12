package eu.kanade.tachiyomi.ui.manga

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
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.SuggestionsControllerBinding
import eu.kanade.tachiyomi.ui.base.controller.BaseController
import eu.kanade.tachiyomi.ui.source.browse.BrowseSourceItem
import eu.kanade.tachiyomi.ui.source.browse.BrowseSourceListHolder
import eu.kanade.tachiyomi.util.system.launchUI
import eu.kanade.tachiyomi.util.system.withIOContext
import eu.kanade.tachiyomi.util.view.GroupedRowDivider
import eu.kanade.tachiyomi.util.view.inflate
import eu.kanade.tachiyomi.util.view.scrollViewWith
import eu.kanade.tachiyomi.util.view.withFadeTransaction
import eu.kanade.tachiyomi.widget.AutofitRecyclerView
import eu.kanade.tachiyomi.widget.LinearLayoutManagerAccurateOffset
import uy.kohesive.injekt.injectLazy

// 8SIX -->

/**
 * Every related manga of a series, in the same grid (or list) and with the same cards as a
 * source's search results, opened from the arrow of the suggestions row on the manga page.
 */
class SuggestionsController(
    bundle: Bundle,
) : BaseController<SuggestionsControllerBinding>(bundle),
    FlexibleAdapter.OnItemClickListener {
    constructor(mangaIds: List<Long>, mangaTitle: String) : this(
        Bundle().apply {
            putLongArray(MANGA_IDS, mangaIds.toLongArray())
            putString(MANGA_TITLE, mangaTitle)
        },
    )

    private val db: DatabaseHelper by injectLazy()
    private val preferences: PreferencesHelper by injectLazy()

    private var adapter: FlexibleAdapter<IFlexible<*>>? = null

    override fun getTitle(): String? = resources?.getString(R.string.suggestions)

    override fun createBinding(inflater: LayoutInflater) = SuggestionsControllerBinding.inflate(inflater)

    override fun onViewCreated(view: View) {
        super.onViewCreated(view)
        val adapter = FlexibleAdapter<IFlexible<*>>(null, this)
        this.adapter = adapter
        val recycler =
            if (preferences.browseAsList().get()) {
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
    }

    // Reloaded each time the screen shows, so "In library" is right after returning from a manga
    override fun onAttach(view: View) {
        super.onAttach(view)
        val ids = args.getLongArray(MANGA_IDS) ?: return
        viewScope.launchUI {
            val browseAsList = preferences.browseAsList()
            val listType = preferences.libraryLayout()
            val outline = preferences.outlineOnCovers()
            val items =
                withIOContext {
                    ids.toList().mapNotNull { db.getManga(it).executeAsBlocking() }.map {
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

    override fun onDestroyView(view: View) {
        adapter = null
        super.onDestroyView(view)
    }

    override fun onItemClick(
        view: View?,
        position: Int,
    ): Boolean {
        val item = adapter?.getItem(position) as? BrowseSourceItem ?: return false
        router.pushController(MangaDetailsController(item.manga, true).withFadeTransaction())
        return false
    }

    private companion object {
        const val MANGA_IDS = "manga_ids"
        const val MANGA_TITLE = "manga_title"
    }
}
// 8SIX <--
