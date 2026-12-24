package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize

/**
 * What the header's cover and the whole cover share: where the header's one is and how far the whole one has come out
 * of it, from 0 on the header to 1 open. The back gesture sets [shown] by hand on the way back.
 */
@Stable
internal class CoverViewerLink(
    isOpen: Boolean,
) {
    var headerBounds: Rect? by mutableStateOf(null)

    val shown = Animatable(if (isOpen) 1f else 0f)

    /** From the tap until the whole cover has landed again, the header's picture is the one travelling. */
    var isAway: Boolean by mutableStateOf(isOpen)
}

@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once by the page's cover host.
internal val LocalCoverViewerLink = staticCompositionLocalOf<CoverViewerLink?> { null }

/** The header's end of the move to the whole cover: it gives the picture up while that one is away. */
@Composable
internal fun Modifier.coverViewerSource(isReduced: Boolean): Modifier {
    val link = LocalCoverViewerLink.current

    if (link == null || isReduced) return this

    return onGloballyPositioned { place -> link.headerBounds = Rect(place.positionInRoot(), place.size.toSize()) }
        .graphicsLayer { alpha = if (link.isAway) 0f else 1f }
}
