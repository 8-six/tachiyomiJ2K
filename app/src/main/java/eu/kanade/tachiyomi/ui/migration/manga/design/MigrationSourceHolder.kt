package eu.kanade.tachiyomi.ui.migration.manga.design

import android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
import android.view.View
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.databinding.MigrationSourceItemBinding
import eu.kanade.tachiyomi.source.icon
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.base.holder.BaseFlexibleViewHolder
import eu.kanade.tachiyomi.util.system.LocaleHelper

class MigrationSourceHolder(
    view: View,
    val adapter: MigrationSourceAdapter,
) : BaseFlexibleViewHolder(view, adapter) {
    private val binding = MigrationSourceItemBinding.bind(view)

    init {
        setDragHandleView(binding.reorder)
    }

    fun bind(
        source: HttpSource,
        sourceEnabled: Boolean,
    ) {
        // 8SIX: spell the language out ("MangaDex (All languages)") instead of a bare "ALL" code
        binding.title.text =
            if (source.includeLangInName(adapter.enabledLanguages, adapter.extensionManager)) {
                "${source.name} (${LocaleHelper.getSourceDisplayName(source.lang, itemView.context)})"
            } else {
                source.name
            }
        // 8SIX: the dimming alone didn't say the row is a checkable one
        binding.enabledCheck.setImageResource(
            if (sourceEnabled) R.drawable.ic_check_box_24dp else R.drawable.ic_check_box_outline_blank_24dp,
        )
        // Update circle letter image.
        itemView.post {
            val icon = source.icon()
            if (icon != null) binding.sourceImage.setImageDrawable(icon)
        }

        if (sourceEnabled) {
            binding.title.alpha = 1.0f
            binding.sourceImage.alpha = 1.0f
            binding.title.paintFlags = binding.title.paintFlags and STRIKE_THRU_TEXT_FLAG.inv()
        } else {
            binding.title.alpha = DISABLED_ALPHA
            binding.sourceImage.alpha = DISABLED_ALPHA
            binding.title.paintFlags = binding.title.paintFlags or STRIKE_THRU_TEXT_FLAG
        }
    }

    /**
     * Called when an item is released.
     *
     * @param position The position of the released item.
     */
    override fun onItemReleased(position: Int) {
        super.onItemReleased(position)
        adapter.updateItems()
    }

    companion object {
        private const val DISABLED_ALPHA = 0.3f
    }
}
