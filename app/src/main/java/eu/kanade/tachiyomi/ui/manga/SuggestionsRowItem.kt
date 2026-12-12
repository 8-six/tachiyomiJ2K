package eu.kanade.tachiyomi.ui.manga

import android.view.View
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.carousel.CarouselLayoutManager
import eu.davidea.flexibleadapter.FlexibleAdapter
import eu.davidea.flexibleadapter.items.AbstractFlexibleItem
import eu.davidea.flexibleadapter.items.IFlexible
import eu.davidea.viewholders.FlexibleViewHolder
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.databinding.SourceGlobalSearchControllerCardBinding
import eu.kanade.tachiyomi.ui.source.globalsearch.GlobalSearchCardAdapter
import eu.kanade.tachiyomi.ui.source.globalsearch.GlobalSearchMangaItem

// 8SIX -->

/**
 * One row of the suggestions screen, drawn like a source's row in global search: its name, what it is, a carousel
 * of covers and an arrow that opens all of them. [results] is null while the row is loading.
 */
class SuggestionsRowItem(
    val id: Long,
    val title: String,
    val subtitle: String,
    private val controller: SuggestionsController,
) : AbstractFlexibleItem<SuggestionsRowItem.Holder>() {
    var results: List<Manga>? = null

    override fun getLayoutRes(): Int = R.layout.source_global_search_controller_card

    override fun createViewHolder(
        view: View,
        adapter: FlexibleAdapter<IFlexible<RecyclerView.ViewHolder>>,
    ) = Holder(view, adapter, controller)

    override fun bindViewHolder(
        adapter: FlexibleAdapter<IFlexible<RecyclerView.ViewHolder>>,
        holder: Holder,
        position: Int,
        payloads: MutableList<Any?>?,
    ) = holder.bind(this)

    override fun equals(other: Any?) = other is SuggestionsRowItem && other.id == id

    override fun hashCode() = id.hashCode()

    class Holder(
        view: View,
        adapter: FlexibleAdapter<*>,
        private val controller: SuggestionsController,
    ) : FlexibleViewHolder(view, adapter) {
        private val binding = SourceGlobalSearchControllerCardBinding.bind(view)
        private val cards = GlobalSearchCardAdapter(controller)
        private var row: SuggestionsRowItem? = null
        private var bound: List<Manga>? = null

        init {
            binding.recycler.layoutManager = CarouselLayoutManager()
            binding.recycler.adapter = cards
            binding.titleWrapper.setOnClickListener { row?.let(controller::onRowClick) }
        }

        fun bind(item: SuggestionsRowItem) {
            row = item
            binding.title.text = item.title
            val results = item.results
            binding.subtitle.isVisible = true
            binding.subtitle.text =
                if (results.isNullOrEmpty()) {
                    item.subtitle
                } else {
                    "${item.subtitle} • ${itemView.resources.getQuantityString(R.plurals.suggestions_count, results.size, results.size)}"
                }
            binding.titleMoreIcon.isVisible = !results.isNullOrEmpty()
            when {
                results == null -> {
                    binding.progress.isVisible = true
                    binding.sourceCard.isVisible = true
                    binding.noResults.isVisible = false
                }
                results.isEmpty() -> {
                    binding.progress.isVisible = false
                    binding.sourceCard.isVisible = false
                    binding.noResults.setText(R.string.no_results_found)
                    binding.noResults.isVisible = true
                }
                else -> {
                    binding.progress.isVisible = false
                    binding.sourceCard.isVisible = true
                    binding.noResults.isVisible = false
                }
            }
            if (results !== bound) {
                cards.updateDataSet(results?.map { GlobalSearchMangaItem(it) })
                bound = results
            }
        }
    }
}
// 8SIX <--
