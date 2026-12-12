package eu.kanade.tachiyomi.widget

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.animation.doOnEnd
import androidx.core.view.WindowInsetsCompat.Type.systemBars
import androidx.core.widget.NestedScrollView
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.viewpager.widget.ViewPager
import com.google.android.material.tabs.TabLayout
import eu.kanade.tachiyomi.databinding.TabbedBottomSheetBinding
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.rootWindowInsetsCompat
import eu.kanade.tachiyomi.util.view.expand
import kotlin.math.max

abstract class TabbedBottomSheetDialog(
    private val activity: Activity,
) : E2EBottomSheetDialog<TabbedBottomSheetBinding>(activity) {
    override fun createBinding(inflater: LayoutInflater) = TabbedBottomSheetBinding.inflate(inflater)

    open var offset = -1

    init {
        val height = (activity as? MainActivity)?.cachedSystemInsets?.top ?: 0
        binding.pager.maxHeight = activity.window.decorView.height - height - 125.dpToPx

        val adapter = TabbedSheetAdapter()
        binding.pager.offscreenPageLimit = 2
        binding.pager.adapter = adapter
        binding.tabs.setupWithViewPager(binding.pager)
        // 8SIX: the sheet is as tall as the page that shows, not the tallest one, like the reader's settings
        binding.pager.currentPage = { getTabViews().getOrNull(binding.pager.currentItem) }
        binding.pager.addOnPageChangeListener(
            object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageSelected(position: Int) {
                    binding.pager.animateToCurrentPage()
                }
            },
        )
    }

    override fun onStart() {
        super.onStart()
        sheetBehavior.skipCollapsed = true
        sheetBehavior.expand()
        getTabViews().forEachIndexed { index, nestedScrollView ->
            val view = nestedScrollView as? NestedScrollView
            view?.isNestedScrollingEnabled = binding.pager.currentItem == index
            view?.requestLayout()
        }
        binding.tabs.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab?) {
                    val view = getTabViews()[tab?.position ?: 0] as? NestedScrollView
                    view?.isNestedScrollingEnabled = true
                    view?.requestLayout()
                }

                override fun onTabUnselected(tab: TabLayout.Tab?) {
                    val view = getTabViews()[tab?.position ?: 0] as? NestedScrollView
                    view?.isNestedScrollingEnabled = false
                    view?.requestLayout()
                }

                override fun onTabReselected(tab: TabLayout.Tab?) {
                    val view = getTabViews()[tab?.position ?: 0] as? NestedScrollView
                    view?.isNestedScrollingEnabled = true
                    view?.requestLayout()
                }
            },
        )
    }

    abstract fun getTabViews(): List<View>

    abstract fun getTabTitles(): List<Int>

    private inner class TabbedSheetAdapter : ViewPagerAdapter() {
        override fun createView(
            container: ViewGroup,
            position: Int,
        ): View = getTabViews()[position]

        override fun getCount(): Int = getTabViews().size

        override fun getPageTitle(position: Int): CharSequence = activity.resources!!.getString(getTabTitles()[position])
    }
}

class MeasuredViewPager
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
    ) : ViewPager(context, attrs) {
        var maxHeight = 0
            set(value) {
                field = value
                requestLayout()
            }

        // 8SIX -->

        /** The page whose height the pager takes; null to take the tallest page, as before. */
        var currentPage: (() -> View?)? = null

        private var animatedHeight = -1
        private var heightAnimator: ValueAnimator? = null

        /** Grows or shrinks to the selected page's height. */
        fun animateToCurrentPage() {
            val page = currentPage?.invoke() ?: return requestLayout()
            if (!isLaidOut || width == 0) return requestLayout()
            val childWidthSpec = MeasureSpec.makeMeasureSpec(max(0, width - paddingLeft - paddingRight), MeasureSpec.EXACTLY)
            page.measure(childWidthSpec, MeasureSpec.UNSPECIFIED)
            val target = page.measuredHeight.coerceAtMost(maxHeight.takeIf { it > 0 } ?: Int.MAX_VALUE)
            heightAnimator?.cancel()
            if (target == height || target == 0) return requestLayout()
            heightAnimator =
                ValueAnimator.ofInt(height, target).apply {
                    duration = resources.getInteger(android.R.integer.config_shortAnimTime).toLong()
                    interpolator = FastOutSlowInInterpolator()
                    addUpdateListener {
                        animatedHeight = it.animatedValue as Int
                        requestLayout()
                    }
                    doOnEnd {
                        animatedHeight = -1
                        requestLayout()
                    }
                    start()
                }
        }
        // 8SIX <--

        override fun onMeasure(
            widthMeasureSpec: Int,
            heightMeasureSpec: Int,
        ) {
            var heightSpec = heightMeasureSpec
            super.onMeasure(widthMeasureSpec, heightSpec)
            var height = 0
            val childWidthSpec =
                MeasureSpec.makeMeasureSpec(
                    max(0, MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight),
                    MeasureSpec.getMode(widthMeasureSpec),
                )
            val page = currentPage?.invoke()?.takeIf { it.parent === this }
            if (page != null) {
                page.measure(childWidthSpec, MeasureSpec.UNSPECIFIED)
                height = page.measuredHeight
            } else {
                for (i in 0 until childCount) {
                    val child = getChildAt(i)
                    child.measure(childWidthSpec, MeasureSpec.UNSPECIFIED)
                    val h = child.measuredHeight
                    if (h > height) height = h
                }
            }
            if (animatedHeight >= 0) height = animatedHeight
            if (height != 0) {
                heightSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
            }
            if (maxHeight < height + (rootWindowInsetsCompat?.getInsets(systemBars())?.bottom ?: 0)) {
                heightSpec = MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST)
            }
            super.onMeasure(widthMeasureSpec, heightSpec)
        }
    }
