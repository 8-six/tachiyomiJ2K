package eu.kanade.tachiyomi.ui.recents.upcoming

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import eu.davidea.flexibleadapter.FlexibleAdapter
import eu.davidea.flexibleadapter.items.AbstractFlexibleItem
import eu.davidea.flexibleadapter.items.IFlexible
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.databinding.RecentMangaItemBinding
import eu.kanade.tachiyomi.databinding.UpcomingSectionItemBinding
import eu.kanade.tachiyomi.util.system.dpToPx

// 8SIX -->

/**
 * The next few expected releases, shown below the grouped Recents sections with a row that opens
 * the full [UpcomingController]. A plain view holder, so its clicks never reach the Recents item
 * click handling, which only knows recent chapters.
 */
class UpcomingSectionItem(
    val entries: List<UpcomingEntry>,
    private val showOutline: Boolean,
    private val uniformCovers: Boolean,
    private val onMangaClick: (Manga) -> Unit,
    private val onViewAll: () -> Unit,
) : AbstractFlexibleItem<UpcomingSectionItem.Holder>() {
    override fun getLayoutRes(): Int = R.layout.upcoming_section_item

    override fun createViewHolder(
        view: View,
        adapter: FlexibleAdapter<IFlexible<RecyclerView.ViewHolder>>,
    ): Holder = Holder(view)

    override fun bindViewHolder(
        adapter: FlexibleAdapter<IFlexible<RecyclerView.ViewHolder>>,
        holder: Holder,
        position: Int,
        payloads: MutableList<Any?>?,
    ) {
        holder.bind(this)
    }

    override fun isDraggable(): Boolean = false

    override fun isSwipeable(): Boolean = false

    override fun equals(other: Any?): Boolean = other is UpcomingSectionItem && entries == other.entries

    override fun hashCode(): Int = entries.hashCode()

    class Holder(
        view: View,
    ) : RecyclerView.ViewHolder(view) {
        private val binding = UpcomingSectionItemBinding.bind(view)

        /** Row views kept across binds, so a rebind only changes their content. */
        private val rowBindings = mutableListOf<RecentMangaItemBinding>()

        init {
            binding.header.title.setText(R.string.upcoming)
            binding.viewAll.title.setText(R.string.view_all_upcoming)
        }

        fun bind(item: UpcomingSectionItem) {
            val inflater = LayoutInflater.from(itemView.context)
            while (rowBindings.size < item.entries.size) {
                rowBindings +=
                    RecentMangaItemBinding.inflate(inflater, binding.rows, false).also {
                        binding.rows.addView(it.root)
                        setupUpcomingRow(it, item.showOutline, item.uniformCovers)
                    }
            }
            val gap = 2.dpToPx
            rowBindings.forEachIndexed { index, row ->
                val entry = item.entries.getOrNull(index)
                row.root.visibility = if (entry == null) View.GONE else View.VISIBLE
                if (entry != null) {
                    val last = index == item.entries.lastIndex
                    bindUpcomingRow(row, entry, showDay = true, onClick = item.onMangaClick)
                    // One group of cards like a Recents section: rounded ends, a small gap between
                    setUpcomingRowCorners(row, top = index == 0, bottom = last)
                    row.root.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = if (last) 0 else gap }
                }
            }
            binding.viewAll.root.setOnClickListener { item.onViewAll() }
        }
    }

    companion object {
        /** Rows shown in Recents; the full list is one tap away. */
        const val MAX_ROWS = 3
    }
}
// 8SIX <--
