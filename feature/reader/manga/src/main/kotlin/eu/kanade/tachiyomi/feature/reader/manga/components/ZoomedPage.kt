package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageZoomState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderAction
import eu.kanade.tachiyomi.feature.reader.manga.state.turnSide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// J2K's pan, a screen's width in this time.
private const val PAN_MILLIS = 250

/**
 * J2K's `navigate_pan`: a tap zone or a key that would turn the page first moves the view across a page with hidden
 * parts on that side, and turns it once the edge is reached. [zoom] is the page on screen.
 */
@Stable
internal class ZoomedPage(
    private val scope: CoroutineScope,
    private val spec: () -> AnimationSpec<Float>,
) {
    var zoom: PageZoomState? = null

    /** Pans instead of the page turn that [action] asks for, and returns whether there was anything left to show. */
    fun panFor(
        state: MangaReaderUiState,
        action: ReaderAction,
    ): Boolean {
        val page = zoom?.takeIf { state.settings.isPanNavigated && state.readingMode.isPaged } ?: return false
        val side = state.turnSide(action)
        val delta = Offset(x = -side * page.viewerWidth, y = 0f)
        val isPanned = side != 0 && page.canPan(delta)

        if (isPanned) scope.launch { page.animatePanBy(delta = delta, spec = spec()) }

        return isPanned
    }
}

@Composable
internal fun rememberZoomedPage(): ZoomedPage {
    val scope = rememberCoroutineScope()
    val spec = rememberUpdatedState(zoomSpec(millis = PAN_MILLIS, isReduced = LocalReduceMotion.current))

    return remember(scope) { ZoomedPage(scope = scope, spec = { spec.value }) }
}
