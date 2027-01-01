package eu.kanade.tachiyomi.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarCover
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarHidden
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding

/** The room the shell's navigation covers on a tab page. */
internal data class NavigationSpace(
    /** The side rail's width. */
    val start: Dp = 0.dp,
    /** The bottom bar's height, whether it shows or not. */
    val bottom: Dp = 0.dp,
    /** How far the bar has slid away, read when a layer is drawn. */
    val bottomHidden: () -> Float = { 0f },
    /** Whether the page shows around the bar, which then hides nothing behind it. */
    val isFloating: Boolean = false,
)

@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Each navigation entry reads it.
internal val LocalNavigationSpace = compositionLocalOf { NavigationSpace() }

/**
 * One page under the shell's navigation. [isTabPage] comes from the page's own route, never from the destination on
 * screen, which is still another one while a tab page is composed under it by a predictive back. A tab page starts
 * beside the rail and runs behind the bar, with the bar's height for its lists in [LocalBottomBarPadding]; any other
 * page takes the whole window. Neither changes while the navigation comes and goes, so no page is resized.
 */
@Composable
internal fun NavigationPage(
    isTabPage: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val space = LocalNavigationSpace.current
    val start = if (isTabPage) space.start else 0.dp
    val bottom = if (isTabPage) space.bottom else 0.dp

    val cover =
        remember(bottom, space.bottomHidden, space.isFloating) {
            { if (space.isFloating) 0.dp else bottom * (1f - space.bottomHidden()) }
        }

    CompositionLocalProvider(
        LocalBottomBarPadding provides bottom,
        LocalBottomBarCover provides cover,
        LocalBottomBarHidden provides space.bottomHidden,
    ) {
        // The room counts as the system insets under it, which the page must not add again.
        Box(
            modifier =
                modifier
                    .padding(start = start)
                    .consumeWindowInsets(PaddingValues(start = start, bottom = bottom)),
        ) {
            content()
        }
    }
}
