package eu.kanade.tachiyomi.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.shape.ShapeAppearanceModel
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.system.AppearanceStyle
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor

/**
 * Shows a list of card rows as one Material 3 grouped block, like the settings pages: 16dp from the sides, 2dp
 * between rows, large corners on the first and last row and small ones between. The corners are worked out from
 * the row's position each frame, so they stay right while rows are dragged to a new order.
 *
 * @param isOutside rows that are not part of the block (such as an explanation above it); they keep their look.
 */
class GroupedCardsDecoration(
    context: Context,
    private val isOutside: (position: Int) -> Boolean = { false },
) : RecyclerView.ItemDecoration() {
    private val side = 16.dpToPx
    private val gap = 2.dpToPx
    private val outer = 20.dpToPx * AppearanceStyle.cornerScale
    private val inner = 4.dpToPx * AppearanceStyle.cornerScale
    private val color = context.getResourceColor(R.attr.colorSurfaceContainer)

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State,
    ) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION || isOutside(position)) return
        outRect.set(side, if (isFirst(position)) 0 else gap, side, 0)
    }

    private fun isFirst(position: Int) = position == 0 || isOutside(position - 1)

    private fun isLast(
        position: Int,
        count: Int,
    ) = position == count - 1 || isOutside(position + 1)

    override fun onDraw(
        c: Canvas,
        parent: RecyclerView,
        state: RecyclerView.State,
    ) {
        val count = parent.adapter?.itemCount ?: return
        parent.children.forEach { child ->
            val card = child as? MaterialCardView ?: return@forEach
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION || isOutside(position)) return@forEach
            val top = if (isFirst(position)) outer else inner
            val bottom = if (isLast(position, count)) outer else inner
            val key = top to bottom
            if (card.getTag(R.id.grouped_card_corners) == key) return@forEach
            card.setTag(R.id.grouped_card_corners, key)
            card.setCardBackgroundColor(color)
            card.shapeAppearanceModel =
                ShapeAppearanceModel
                    .builder()
                    .setTopLeftCornerSize(top)
                    .setTopRightCornerSize(top)
                    .setBottomLeftCornerSize(bottom)
                    .setBottomRightCornerSize(bottom)
                    .build()
        }
    }
}
