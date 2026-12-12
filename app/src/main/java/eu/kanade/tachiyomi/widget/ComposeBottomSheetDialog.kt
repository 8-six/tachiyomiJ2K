package eu.kanade.tachiyomi.widget

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.google.android.material.bottomsheet.BottomSheetDialog
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.compose.AppComposeTheme
import eu.kanade.tachiyomi.util.system.CoverScheme

/**
 * A [BottomSheetDialog] that hosts Compose content instead of an inflated/bound XML layout.
 *
 * Content is wrapped in [AppComposeTheme], which reads [activity]'s currently active theme
 * attributes, so it automatically matches whichever of the app's dynamic Material3 themes is
 * selected.
 *
 * The dialog's window is a separate view hierarchy from the activity's, so [ComposeView] can't
 * find a [androidx.lifecycle.LifecycleOwner]/[androidx.lifecycle.ViewModelStoreOwner]/
 * [androidx.savedstate.SavedStateRegistryOwner] on its own the way it would inside the activity's
 * own content view - those are propagated from [activity] explicitly below.
 */
class ComposeBottomSheetDialog(
    private val activity: ComponentActivity,
    // 8SIX -->
    private val accent: Int? = null,
    // 8SIX <--
) : BottomSheetDialog(CoverScheme.wrap(activity, accent)) {
    private val composeView = ComposeView(activity)

    // 8SIX -->
    private val isLight: Boolean
    // 8SIX <--

    init {
        composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        composeView.setViewTreeLifecycleOwner(activity)
        composeView.setViewTreeViewModelStoreOwner(activity)
        composeView.setViewTreeSavedStateRegistryOwner(activity)

        // 8SIX: scrolling cooperates with the sheet through rememberNestedScrollInteropConnection in
        // setContent. The outer ComposeView must not be marked nested-scrolling itself: the sheet
        // would pick it as its scrolling child and ignore the events, which come from the inner view.
        setContentView(composeView)

        isLight = WindowInsetsControllerCompat(activity.window, activity.window.decorView).isAppearanceLightStatusBars
        applyBarAppearance()
    }

    // 8SIX -->

    /** Same bar handling as [E2EBottomSheetDialog]; the window resets it when it is attached. */
    private fun applyBarAppearance() {
        window?.let { window ->
            val wic = WindowInsetsControllerCompat(window, composeView)
            wic.isAppearanceLightNavigationBars = isLight
            wic.isAppearanceLightStatusBars = false
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applyBarAppearance()
    }

    override fun onStart() {
        super.onStart()
        // The sheet behind the Compose content is drawn in the cover's colors on every Android version
        accent?.let { accent ->
            findViewById<android.view.View>(com.google.android.material.R.id.design_bottom_sheet)?.backgroundTintList =
                android.content.res.ColorStateList
                    .valueOf(CoverScheme.sheetBackground(accent, CoverScheme.isDark(activity)))
        }
    }
    // 8SIX <--

    fun setContent(content: @Composable () -> Unit) {
        composeView.setContent {
            AppComposeTheme(accent) {
                // Establishes LocalContentColor for descendants; without it, any Text with no
                // explicit color falls back to Compose's hardcoded black default instead of the
                // theme's onSurface, which only happens to read fine in light mode.
                // 8SIX -->
                // Transparent so the sheet's own themed, rounded background shows like the XML sheets;
                // the pill and nav bar padding match E2EBottomSheetDialog layouts.
                Surface(color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface) {
                    // 8SIX: hands content scrolls to the sheet, so scrolling up expands it first and
                    // scrolling down at the top collapses it, like the XML sheets
                    Box(modifier = Modifier.nestedScroll(rememberNestedScrollInteropConnection()).navigationBarsPadding()) {
                        Box(modifier = Modifier.padding(top = 16.dp)) { content() }
                        SheetPill(modifier = Modifier.align(Alignment.TopCenter).padding(top = 5.dp))
                    }
                }
                // 8SIX <--
            }
        }
    }
}

// 8SIX -->

/**
 * The app's `draggable_pill` (50x4dp, fully rounded), drawn like in the XML sheets (25%
 * `colorOnBackground`). Drawn directly: `painterResource` cannot load XML shape drawables and
 * throws at runtime.
 */
@Composable
fun SheetPill(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.drag_handle)
    Box(
        modifier =
            modifier
                .size(width = 50.dp, height = 4.dp)
                .alpha(0.25f)
                .background(MaterialTheme.colorScheme.onBackground, RoundedCornerShape(percent = 50))
                .semantics { contentDescription = description },
    )
}
// 8SIX <--
