package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelPageCover

/** What the search covers while it is open: its bar over the top of the text and the keyboard over the bottom. */
@Composable
internal fun searchInsets(
    isOpen: Boolean,
    barHeight: Int,
): WindowInsets {
    val top by animateIntAsState(
        targetValue = if (isOpen) barHeight else 0,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "searchTop",
    )
    val bar = WindowInsets(top = top.coerceAtLeast(0))

    return if (isOpen) bar.union(WindowInsets.ime) else bar
}

/** The part of these insets that reaches a page, which stands between the margins [above] and [below] it. */
@Composable
internal fun WindowInsets.overPage(
    above: Dp,
    below: Dp,
): NovelPageCover {
    val density = LocalDensity.current

    return with(density) {
        NovelPageCover(
            top = (getTop(density) - above.roundToPx()).coerceAtLeast(0),
            bottom = (getBottom(density) - below.roundToPx()).coerceAtLeast(0),
        )
    }
}
