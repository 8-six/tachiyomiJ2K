package eu.kanade.tachiyomi.ui.main

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** What the bottom bar takes from a page: whether the one appearing now sits above it, and by how much. */
internal data class BottomBarSpace(
    val isPageWithBar: Boolean,
    val height: Dp,
)

/** Null beside a side rail, where no page gives up room at the bottom. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Each navigation entry reads it.
internal val LocalBottomBarSpace = compositionLocalOf<BottomBarSpace?> { null }

/**
 * Leaves room for the bottom bar under a page that appeared over it. The page decides once: a tab page keeps its size
 * while the bar slides away for a full page, and that page starts at full height, so neither jumps mid transition.
 */
@Composable
internal fun Modifier.bottomBarSpace(): Modifier {
    val space = LocalBottomBarSpace.current

    return if (space == null) this else pageRoom(space)
}

@Composable
private fun Modifier.pageRoom(space: BottomBarSpace): Modifier {
    val hasBar = remember { space.isPageWithBar }
    val room = PaddingValues(bottom = if (hasBar) space.height else 0.dp)

    return padding(room).consumeWindowInsets(room)
}
