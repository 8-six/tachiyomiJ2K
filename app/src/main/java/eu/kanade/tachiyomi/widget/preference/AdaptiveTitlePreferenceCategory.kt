package eu.kanade.tachiyomi.widget.preference

import android.content.Context
import androidx.core.view.updateLayoutParams
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceViewHolder
import androidx.recyclerview.widget.RecyclerView
import eu.kanade.tachiyomi.util.system.dpToPx

/**
 * PreferenceCategory that hides the title placeholder layout if the title is unset
 */
class AdaptiveTitlePreferenceCategory(
    context: Context,
) : PreferenceCategory(context) {
    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        // 8SIX: an untitled category still separates its group from the one above with a small gap; the
        // height is set both ways because header views are recycled between categories
        holder.itemView.updateLayoutParams<RecyclerView.LayoutParams> {
            height = if (title.isNullOrBlank()) UNTITLED_GAP.dpToPx else RecyclerView.LayoutParams.WRAP_CONTENT
            topMargin = 0
        }
    }

    private companion object {
        const val UNTITLED_GAP = 16
    }
}
