package eu.kanade.tachiyomi.widget.preference

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.widget.ImageView
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceGroupAdapter
import androidx.preference.PreferenceViewHolder
import androidx.recyclerview.widget.RecyclerView
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.view.UiDensity

/**
 * Draws settings as Material 3 grouped lists (as in Android's own Settings): the rows between two section headers
 * sit in one rounded block, 2dp apart, with large outer and small inner corners.
 *
 * @param tonalIcons puts each row's icon in a tonal circle (the main Settings page).
 */
class GroupedPreferenceAdapter(
    group: PreferenceGroup,
    private val tonalIcons: Boolean = false,
) : PreferenceGroupAdapter(group) {
    override fun onBindViewHolder(
        holder: PreferenceViewHolder,
        position: Int,
    ) {
        super.onBindViewHolder(holder, position)
        val preference = getItem(position) ?: return
        val view = holder.itemView
        if (preference is PreferenceCategory) return
        val first = position == 0 || getItem(position - 1) is PreferenceCategory
        val last = position == itemCount - 1 || getItem(position + 1) is PreferenceCategory
        view.background = rowBackground(view, first, last)
        // Content that scrolls sideways (the theme picker) stays inside the rounded block
        view.clipToOutline = true
        if (tonalIcons) {
            symmetricIconRow(holder)
        } else {
            applyDensity(view, holder.findViewById(android.R.id.title)?.parent as? View)
        }
        view.updateLayoutParams<RecyclerView.LayoutParams> {
            marginStart = SIDE_MARGIN.dpToPx
            marginEnd = SIDE_MARGIN.dpToPx
            topMargin = if (first) 0 else GAP.dpToPx
        }
        if (tonalIcons) tonalIcon(holder)
    }

    private fun rowBackground(
        view: View,
        first: Boolean,
        last: Boolean,
    ): RippleDrawable {
        val outer = OUTER_RADIUS.dpToPx.toFloat()
        val inner = INNER_RADIUS.dpToPx.toFloat()
        val top = if (first) outer else inner
        val bottom = if (last) outer else inner
        val radii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)

        fun shape(color: Int) =
            GradientDrawable().apply {
                cornerRadii = radii
                setColor(color)
            }
        val context = view.context
        return RippleDrawable(
            ColorStateList.valueOf(context.getResourceColor(R.attr.colorControlHighlight)),
            shape(context.getResourceColor(R.attr.colorSurfaceContainer)),
            shape(android.graphics.Color.WHITE),
        )
    }

    /**
     * Settings → Appearance → Density: rows lose a quarter (Comfortable) or half (Compact) of their vertical room, like
     * the other lists' rows. The room is the row's own padding and minimum height plus its text block's padding.
     */
    private fun applyDensity(
        view: View,
        text: View?,
    ) {
        val scale =
            when (UiDensity.level) {
                UiDensity.COMFORTABLE -> 0.75f
                UiDensity.COMPACT -> 0.5f
                else -> 1f
            }
        listOfNotNull(view, text?.takeIf { it !== view }).forEach { target ->
            val base =
                target.getTag(R.id.density_base_padding) as? IntArray
                    ?: intArrayOf(target.paddingTop, target.paddingBottom, target.minimumHeight)
                        .also { target.setTag(R.id.density_base_padding, it) }
            target.updatePadding(top = (base[0] * scale).toInt(), bottom = (base[1] * scale).toInt())
            // Never below a 48dp touch target
            target.minimumHeight = if (base[2] == 0) 0 else maxOf((base[2] * scale).toInt(), 48.dpToPx)
        }
    }

    /** The icon circle sits 12dp from the block's start, top and bottom edges alike. */
    private fun symmetricIconRow(holder: PreferenceViewHolder) {
        val view = holder.itemView
        view.updatePadding(left = ICON_INSET.dpToPx)
        view.minimumHeight = (ICON_SIZE + 2 * ICON_INSET).dpToPx
        (holder.findViewById(android.R.id.title)?.parent as? View)?.updatePadding(top = ICON_INSET.dpToPx, bottom = ICON_INSET.dpToPx)
    }

    private fun tonalIcon(holder: PreferenceViewHolder) {
        val icon = holder.findViewById(android.R.id.icon) as? ImageView ?: return
        val context = icon.context
        icon.background =
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(context.getResourceColor(R.attr.colorSecondaryContainer))
            }
        val padding = 8.dpToPx
        icon.setPadding(padding, padding, padding, padding)
        icon.imageTintList = ColorStateList.valueOf(context.getResourceColor(R.attr.colorOnSecondaryContainer))
    }

    companion object {
        const val SIDE_MARGIN = 16
        const val GAP = 2
        const val OUTER_RADIUS = 20
        const val INNER_RADIUS = 4

        /** Tonal icon circle: a 24dp icon with 8dp around it, and its distance to the block's edges. */
        const val ICON_SIZE = 40
        const val ICON_INSET = 12
    }
}
