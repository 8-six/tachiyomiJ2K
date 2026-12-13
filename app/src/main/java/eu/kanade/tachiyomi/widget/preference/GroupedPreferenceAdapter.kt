package eu.kanade.tachiyomi.widget.preference

import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.TouchDelegate
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.TooltipCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceGroupAdapter
import androidx.preference.PreferenceViewHolder
import androidx.recyclerview.widget.RecyclerView
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.system.AppearanceStyle
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.view.UiDensity

/**
 * Draws settings as Material 3 grouped lists (as in Android's own Settings): the rows between two section headers
 * sit in one rounded block, 2dp apart, with large outer and small inner corners.
 *
 * @param tonalIcons puts each row's icon in a tonal circle (the main Settings page).
 * @param showIcons false hides every row's icon (Settings → Appearance → "Icons in Settings").
 */
class GroupedPreferenceAdapter(
    group: PreferenceGroup,
    private val tonalIcons: Boolean = false,
    private val showIcons: Boolean = true,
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
        markModified(holder, preference)
        if (!showIcons) {
            holder.findViewById(R.id.icon_frame)?.isVisible = false
            holder.findViewById(android.R.id.icon)?.isVisible = false
        }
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
        val scale = AppearanceStyle.cornerScale
        val outer = OUTER_RADIUS.dpToPx * scale
        val inner = INNER_RADIUS.dpToPx * scale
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

    /**
     * A changed setting gets a red asterisk after its title and a restore button at the end of its row. The button's
     * icon lines up with the row's end (where a switch would end); next to a switch it sits just before it.
     */
    private fun markModified(
        holder: PreferenceViewHolder,
        preference: Preference,
    ) {
        val view = holder.itemView
        val title = (holder.findViewById(android.R.id.title) ?: holder.findViewById(R.id.slider_title)) as? TextView
        val restore = holder.findViewById(R.id.restore_default) ?: return
        view.touchDelegate = null
        if (title == null || !PreferenceDefaults.isModified(preference)) {
            restore.isVisible = false
            restore.setOnClickListener(null)
            title?.contentDescription = null
            return
        }
        val context = view.context
        val text = title.text ?: ""
        title.text =
            SpannableStringBuilder(text).append(
                "\u00A0*",
                ForegroundColorSpan(context.getResourceColor(R.attr.colorError)),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        title.contentDescription = context.getString(R.string.setting_modified_, text)

        val label = PreferenceDefaults.defaultLabel(preference)
        val description =
            if (label != null) context.getString(R.string.restore_default_, label) else context.getString(R.string.restore_default)
        restore.contentDescription = description
        TooltipCompat.setTooltipText(restore, description)
        restore.isVisible = true
        val inRow = restore.parent === view
        restore.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            // The 24dp icon has 12dp of touch area around it. Pulled into the row's end padding, the icon ends where a
            // switch would; pulled into a switch's 16dp start padding, it sits 16dp before the switch. Up and down it
            // keeps the 48dp button from making a title line taller
            marginEnd = -RESTORE_INSET.dpToPx
            topMargin = if (inRow) 0 else -RESTORE_INSET.dpToPx
            bottomMargin = topMargin
        }
        if (!inRow) {
            // The button reaches past its title line, so the row passes those touches on to keep a 48dp target
            view.post {
                if (!restore.isVisible) return@post
                val area = Rect()
                restore.getHitRect(area)
                (view as? ViewGroup)?.offsetDescendantRectToMyCoords(restore.parent as View, area)
                view.touchDelegate = TouchDelegate(area, restore)
            }
        }
        restore.setOnClickListener {
            if (PreferenceDefaults.restore(preference)) {
                val position = holder.bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) notifyItemChanged(position)
            }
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

        /** Touch area around the restore button's icon. */
        const val RESTORE_INSET = 12
    }
}
