package eu.kanade.tachiyomi.ui.source

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import eu.davidea.flexibleadapter.FlexibleAdapter
import eu.davidea.flexibleadapter.items.IFlexible
import eu.kanade.tachiyomi.databinding.SourceHeaderItemBinding
import eu.kanade.tachiyomi.ui.base.holder.BaseFlexibleViewHolder
import eu.kanade.tachiyomi.util.system.LocaleHelper

class LangHolder(
    view: View,
    adapter: FlexibleAdapter<IFlexible<RecyclerView.ViewHolder>>,
) : BaseFlexibleViewHolder(view, adapter) {
    fun bind(item: LangItem) {
        val binding = SourceHeaderItemBinding.bind(itemView)
        binding.title.text = LocaleHelper.getSourceDisplayName(item.code, itemView.context)
        // 8SIX -->
        // The language's flag before its name, like Komikku's sources list
        val flag =
            flagRes(item.code)?.let {
                androidx.core.content.ContextCompat
                    .getDrawable(itemView.context, it)
            }
        flag?.let {
            val height = (itemView.resources.displayMetrics.density * 14).toInt()
            val width = if (it.intrinsicHeight > 0) height * it.intrinsicWidth / it.intrinsicHeight else height
            it.setBounds(0, 0, width, height)
        }
        binding.title.setCompoundDrawablesRelative(flag, null, null, null)
        binding.title.compoundDrawablePadding = (itemView.resources.displayMetrics.density * 8).toInt()
        // 8SIX <--
    }

    // 8SIX -->
    private fun flagRes(code: String): Int? {
        if (code == SourcePresenter.PINNED_KEY || code == SourcePresenter.LAST_USED_KEY) return null
        return flagCache
            .getOrPut(code) {
                val resources = itemView.resources
                val pkg = itemView.context.packageName
                @Suppress("DiscouragedApi")
                resources.getIdentifier("ic_flag_${code.replace("-", "_")}", "drawable", pkg).takeIf { it != 0 }
                    ?: resources.getIdentifier("ic_flag_${code.substringBefore("-")}", "drawable", pkg)
            }.takeIf { it != 0 }
    }

    private companion object {
        // getIdentifier is a slow string lookup; the answer never changes while the app runs
        val flagCache = HashMap<String, Int>()
    }
    // 8SIX <--
}
