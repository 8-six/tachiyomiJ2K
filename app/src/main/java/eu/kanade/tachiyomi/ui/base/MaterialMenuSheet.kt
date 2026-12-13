package eu.kanade.tachiyomi.ui.base

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Rect
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mikepenz.fastadapter.FastAdapter
import com.mikepenz.fastadapter.adapters.ItemAdapter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.databinding.BottomMenuSheetBinding
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.view.RecyclerWindowInsetsListener
import eu.kanade.tachiyomi.util.view.checkHeightThen
import eu.kanade.tachiyomi.util.view.expand
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog
import kotlin.math.max
import kotlin.math.min

class MaterialMenuSheet(
    activity: Activity,
    private val items: List<MenuSheetItem>,
    title: String? = null,
    selectedId: Int? = null,
    maxHeight: Int? = null,
    showDivider: Boolean = false,
    subtitle: String? = null,
    // 8SIX: a manga's cover color, see E2EBottomSheetDialog
    accent: Int? = null,
    onMenuItemClicked: (MaterialMenuSheet, Int) -> Boolean,
) : E2EBottomSheetDialog<BottomMenuSheetBinding>(activity, accent) {
    override fun createBinding(inflater: LayoutInflater) = BottomMenuSheetBinding.inflate(inflater)

    private val fastAdapter: FastAdapter<MaterialMenuSheetItem>
    private val itemAdapter = ItemAdapter<MaterialMenuSheetItem>()

    override var recyclerView: RecyclerView? = binding.menuSheetRecycler

    init {
        binding.menuSheetLayout.checkHeightThen {
            binding.menuSheetRecycler.updateLayoutParams<ConstraintLayout.LayoutParams> {
                val fullHeight = activity.window.decorView.height
                val insets = (activity as? MainActivity)?.cachedSystemInsets
                matchConstraintMaxHeight =
                    min(
                        (maxHeight ?: fullHeight) + (insets?.bottom ?: 0),
                        fullHeight - (insets?.top ?: 0) - binding.titleLayout.height - 26.dpToPx,
                    )
            }
        }

        binding.divider.isVisible = showDivider

        fastAdapter = FastAdapter.with(itemAdapter)
        fastAdapter.setHasStableIds(true)
        itemAdapter.set(items.map(::MaterialMenuSheetItem))

        binding.menuSheetRecycler.layoutManager = LinearLayoutManager(context)
        binding.menuSheetRecycler.adapter = fastAdapter
        // 8SIX -->
        if (items.any { it.dividerAbove }) {
            binding.menuSheetRecycler.addItemDecoration(GroupDivider(activity) { pos -> items.getOrNull(pos)?.dividerAbove == true })
        }
        // 8SIX <--

        fastAdapter.onClickListener = { _, _, item, _ ->
            val shouldDismiss = onMenuItemClicked(this@MaterialMenuSheet, item.sheetItem.id)
            if (shouldDismiss) {
                dismiss()
            }
            false
        }

        sheetBehavior.expand()
        sheetBehavior.skipCollapsed = true

        binding.menuSheetRecycler.setOnApplyWindowInsetsListener(RecyclerWindowInsetsListener)
        binding.titleLayout.isVisible = title != null || subtitle != null
        binding.toolbarTitle.isVisible = title != null
        binding.toolbarTitle.text = title
        binding.toolbarSubtitle.isVisible = subtitle != null
        binding.toolbarSubtitle.text = subtitle

        if (selectedId != null) {
            val pos = max(items.indexOfFirst { it.id == selectedId }, 0)
            itemAdapter.getAdapterItem(pos).isSelected = true
            binding.root.post {
                binding.root.post {
                    binding.menuSheetRecycler.scrollBy(
                        0,
                        pos * 48.dpToPx - binding.menuSheetRecycler.height / 2,
                    )
                }
            }
        }

        var isElevated = false
        var elevationAnimator: ValueAnimator? = null

        fun elevate(elevate: Boolean) {
            elevationAnimator?.cancel()
            isElevated = elevate
            elevationAnimator?.cancel()
            // 8SIX: the sheet's own color at rest, one step up once the list scrolls under the title
            val nonElevateColor = context.getResourceColor(R.attr.colorSurfaceContainerLow)
            val elevateColor = context.getResourceColor(R.attr.colorSurfaceContainer)

            elevationAnimator =
                ValueAnimator.ofArgb(
                    if (elevate) nonElevateColor else elevateColor,
                    if (elevate) elevateColor else nonElevateColor,
                )

            elevationAnimator?.addUpdateListener {
                binding.titleLayout.backgroundTintList = ColorStateList.valueOf(it.animatedValue as Int)
            }
            elevationAnimator?.start()
        }
        elevate(binding.menuSheetRecycler.canScrollVertically(-1))
        if (binding.titleLayout.isVisible) {
            binding.menuSheetRecycler.addOnScrollListener(
                object : RecyclerView.OnScrollListener() {
                    override fun onScrolled(
                        recyclerView: RecyclerView,
                        dx: Int,
                        dy: Int,
                    ) {
                        val notAtTop = binding.menuSheetRecycler.canScrollVertically(-1)
                        if (notAtTop != isElevated) {
                            elevate(notAtTop)
                        }
                    }
                },
            )
        }
    }

    private fun clearEndDrawables() {
        itemAdapter.adapterItems.forEach { it.isSelected = false }
    }

    fun setDrawable(
        id: Int,
        @DrawableRes drawableRes: Int,
        clearAll: Boolean = true,
    ) {
        if (clearAll) {
            clearEndDrawables()
        }
        val pos = max(items.indexOfFirst { it.id == id }, 0)
        val item = itemAdapter.getAdapterItem(pos)
        item.sheetItem.endDrawableRes = drawableRes
        item.isSelected = true
        fastAdapter.notifyAdapterDataSetChanged()
    }

    data class MenuSheetItem(
        val id: Int,
        @DrawableRes val drawable: Int = 0,
        @StringRes val textRes: Int = 0,
        val text: String? = null,
        var endDrawableRes: Int = 0,
        // 8SIX: starts a new group, drawn with a divider above it
        val dividerAbove: Boolean = false,
    )

    // 8SIX -->

    /** An inset divider with a little space above the items that start a group. */
    private class GroupDivider(
        context: Context,
        private val startsGroup: (Int) -> Boolean,
    ) : RecyclerView.ItemDecoration() {
        private val divider =
            context.obtainStyledAttributes(intArrayOf(android.R.attr.listDivider)).let {
                val drawable = it.getDrawable(0)!!.mutate()
                it.recycle()
                drawable
            }
        private val gap = 8.dpToPx

        override fun getItemOffsets(
            outRect: Rect,
            view: View,
            parent: RecyclerView,
            state: RecyclerView.State,
        ) {
            val position = parent.getChildAdapterPosition(view)
            if (position > 0 && startsGroup(position)) outRect.set(0, gap * 2 + divider.intrinsicHeight, 0, 0) else outRect.setEmpty()
        }

        override fun onDraw(
            c: Canvas,
            parent: RecyclerView,
            state: RecyclerView.State,
        ) {
            for (i in 0 until parent.childCount) {
                val child = parent.getChildAt(i)
                val position = parent.getChildAdapterPosition(child)
                if (position <= 0 || !startsGroup(position)) continue
                val top = child.top - gap - divider.intrinsicHeight
                divider.setBounds(
                    parent.paddingStart + 16.dpToPx,
                    top,
                    parent.width - parent.paddingEnd - 16.dpToPx,
                    top + divider.intrinsicHeight,
                )
                divider.draw(c)
            }
        }
    }
    // 8SIX <--
}
