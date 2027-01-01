package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration

/**
 * For an element that is dragged sideways in or around a list: it waits for twice the usual slop, while the list that
 * scrolls up and down waits for the usual one. A slanted finger then scrolls, and only one that goes clearly sideways
 * drags. Provide it to the element as its [LocalViewConfiguration], and the usual one again to what is inside.
 */
@Composable
fun rememberSidewaysSlop(): ViewConfiguration {
    val usual = LocalViewConfiguration.current

    return remember(usual) { DoubledSlop(usual) }
}

private class DoubledSlop(
    private val usual: ViewConfiguration,
) : ViewConfiguration by usual {
    override val touchSlop: Float
        get() = usual.touchSlop * 2
}
