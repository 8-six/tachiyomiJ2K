package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/** What the header's cover and the whole cover share: the transition they move in and whether it is open. */
@OptIn(ExperimentalSharedTransitionApi::class)
internal data class CoverViewerLink(
    val transition: SharedTransitionScope,
    val openState: State<Boolean>,
)

internal const val COVER_VIEWER_ELEMENT = "cover_viewer"

@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Set once by the page's cover host.
internal val LocalCoverViewerLink = staticCompositionLocalOf<CoverViewerLink?> { null }

/** The header's end of the move to the whole cover: it gives the picture up while that one is open. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.coverViewerSource(isReduced: Boolean): Modifier {
    val link = LocalCoverViewerLink.current

    if (link == null || isReduced) return this

    return with(link.transition) {
        this@coverViewerSource.sharedElementWithCallerManagedVisibility(
            sharedContentState = rememberSharedContentState(COVER_VIEWER_ELEMENT),
            visible = !link.openState.value,
        )
    }
}
