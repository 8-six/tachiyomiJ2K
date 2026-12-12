package eu.kanade.tachiyomi.widget

import android.app.Activity
import android.content.res.ColorStateList
import android.os.Build
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import eu.kanade.tachiyomi.util.system.CoverScheme

/**
 * Edge to Edge BottomSheetDialog that uses a custom theme and settings to extend pass the nav bar
 */
@Suppress("LeakingThis")
abstract class E2EBottomSheetDialog<VB : ViewBinding>(
    activity: Activity,
    // 8SIX: a manga's cover color, to draw the sheet in the cover's colors (see CoverScheme)
    private val accent: Int? = null,
) : BottomSheetDialog(CoverScheme.wrap(activity, accent)) {
    protected val binding: VB

    protected val sheetBehavior: BottomSheetBehavior<*>
    protected open var recyclerView: RecyclerView? = null

    private val isLight: Boolean

    init {
        // 8SIX: inflated with the cover's colors when there is an accent; otherwise exactly as before
        binding = createBinding(if (accent == null) activity.layoutInflater else LayoutInflater.from(context))
        setContentView(binding.root)
        // Below Android 11 the theme can't take the cover's colors, so at least the sheet itself does
        if (accent != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            binding.root.backgroundTintList =
                ColorStateList.valueOf(CoverScheme.sheetBackground(accent, CoverScheme.isDark(activity)))
        }

        sheetBehavior = BottomSheetBehavior.from(binding.root.parent as ViewGroup)

        val contentView = binding.root

        val aWic = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
        isLight = aWic.isAppearanceLightStatusBars
        window?.let { window ->
            val wic = WindowInsetsControllerCompat(window, binding.root)
            wic.isAppearanceLightNavigationBars = isLight
            wic.isAppearanceLightStatusBars = false
        }
        contentView.requestLayout()
    }

    override fun onStart() {
        super.onStart()
        recyclerView?.let { recyclerView ->
            recyclerView.addOnScrollListener(
                object : RecyclerView.OnScrollListener() {
                    override fun onScrollStateChanged(
                        recyclerView: RecyclerView,
                        newState: Int,
                    ) {
                        super.onScrollStateChanged(recyclerView, newState)
                        if (newState == RecyclerView.SCROLL_STATE_IDLE ||
                            newState == RecyclerView.SCROLL_STATE_SETTLING
                        ) {
                            sheetBehavior.isDraggable = true
                        } else {
                            sheetBehavior.isDraggable = !recyclerView.canScrollVertically(-1)
                        }
                    }
                },
            )
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        window?.let { window ->
            val wic = WindowInsetsControllerCompat(window, binding.root)
            wic.isAppearanceLightNavigationBars = isLight
            wic.isAppearanceLightStatusBars = false
        }
    }

    abstract fun createBinding(inflater: LayoutInflater): VB
}
