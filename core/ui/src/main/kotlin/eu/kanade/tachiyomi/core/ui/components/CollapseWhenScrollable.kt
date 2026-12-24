package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * A large title's [bar] connection that takes no scroll until the content under it has moved: a page that fits keeps
 * its title, where the bar alone would fold on any drag up.
 */
internal class CollapseWhenScrollable(
    private val bar: NestedScrollConnection,
) : NestedScrollConnection {
    private var isScrollable = false

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (isScrollable) bar.onPreScroll(available = available, source = source) else Offset.Zero

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (consumed.y != 0f) isScrollable = true

        return bar.onPostScroll(consumed = consumed, available = available, source = source)
    }

    override suspend fun onPreFling(available: Velocity): Velocity =
        if (isScrollable) bar.onPreFling(available) else Velocity.Zero

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity = if (isScrollable) bar.onPostFling(consumed = consumed, available = available) else Velocity.Zero
}
