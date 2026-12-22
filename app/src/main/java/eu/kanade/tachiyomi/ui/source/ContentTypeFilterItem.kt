package eu.kanade.tachiyomi.ui.source

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButtonToggleGroup
import eu.davidea.flexibleadapter.FlexibleAdapter
import eu.davidea.flexibleadapter.items.AbstractFlexibleItem
import eu.davidea.flexibleadapter.items.IFlexible
import eu.davidea.viewholders.FlexibleViewHolder
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.ContentType
import eu.kanade.tachiyomi.novel.NovelSourceRegistry
import eu.kanade.tachiyomi.source.Source

// 8SIX -->

/** Sources shown in Browse and in global search: all, manga only or novels only. */
object SourceContentTypeFilter {
    const val ALL = -1

    fun matches(
        source: Source,
        type: Int,
    ): Boolean =
        when (type) {
            ContentType.MANGA -> !NovelSourceRegistry.isNovelSource(source.id)
            ContentType.NOVEL -> NovelSourceRegistry.isNovelSource(source.id)
            else -> true
        }

    /** The row is shown only when there are sources of both kinds. */
    fun isUseful(sources: List<Source>): Boolean {
        val novels = sources.count { NovelSourceRegistry.isNovelSource(it.id) }
        return novels in 1 until sources.size
    }
}

/** A connected button group, All | Manga | Novel, at the top of a source list. */
class ContentTypeFilterItem(
    private val selected: () -> Int,
    private val onSelect: (Int) -> Unit,
) : AbstractFlexibleItem<ContentTypeFilterItem.Holder>() {
    override fun getLayoutRes(): Int = R.layout.content_type_filter_header

    override fun createViewHolder(
        view: View,
        adapter: FlexibleAdapter<IFlexible<RecyclerView.ViewHolder>>,
    ): Holder = Holder(view, adapter)

    override fun bindViewHolder(
        adapter: FlexibleAdapter<IFlexible<RecyclerView.ViewHolder>>,
        holder: Holder,
        position: Int,
        payloads: MutableList<Any>,
    ) {
        holder.group.clearOnButtonCheckedListeners()
        holder.group.check(buttonOf(selected()))
        holder.group.addOnButtonCheckedListener { _, id, checked ->
            if (checked) onSelect(typeOf(id))
        }
    }

    private fun buttonOf(type: Int) =
        when (type) {
            ContentType.MANGA -> R.id.type_manga
            ContentType.NOVEL -> R.id.type_novel
            else -> R.id.type_all
        }

    private fun typeOf(id: Int) =
        when (id) {
            R.id.type_manga -> ContentType.MANGA
            R.id.type_novel -> ContentType.NOVEL
            else -> SourceContentTypeFilter.ALL
        }

    override fun isSelectable() = false

    override fun isSwipeable() = false

    override fun isDraggable() = false

    override fun equals(other: Any?): Boolean = this === other

    override fun hashCode(): Int = System.identityHashCode(this)

    class Holder(
        view: View,
        adapter: FlexibleAdapter<IFlexible<RecyclerView.ViewHolder>>,
    ) : FlexibleViewHolder(view, adapter) {
        val group: MaterialButtonToggleGroup = view.findViewById(R.id.content_type_group)
    }
}
// 8SIX <--
