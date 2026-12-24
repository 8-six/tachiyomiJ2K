package eu.kanade.tachiyomi.feature.manga.overlays

import android.app.Activity
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.view.WindowCompat
import eu.kanade.tachiyomi.feature.manga.components.CoverViewerLink
import eu.kanade.tachiyomi.feature.manga.components.LocalCoverViewerLink

/**
 * The details page with the whole cover over it, in the same window so the header's cover can move into it and back.
 * Back closes it, following the gesture; while it is open the page under it is out of the screen reader's and the
 * keyboard's reach.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun EntryCoverHost(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    viewer: @Composable AnimatedVisibilityScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = remember { SeekableTransitionState(isOpen) }
    val transition = rememberTransition(transitionState = state, label = "cover")
    val open = rememberUpdatedState(isOpen)
    val dismiss = rememberUpdatedState(onDismiss)

    // Counts the gestures let go, each of which sends the cover back where it was.
    var cancelled by remember { mutableIntStateOf(0) }

    LaunchedEffect(isOpen, cancelled) { state.animateTo(isOpen) }

    PredictiveBackHandler(enabled = isOpen) { gesture ->
        var isCommitted = false

        try {
            gesture.collect { event -> state.seekTo(fraction = event.progress, targetState = false) }
            isCommitted = true
            dismiss.value()
        } finally {
            if (!isCommitted) cancelled++
        }
    }

    SharedTransitionLayout(modifier = modifier) {
        val link = remember(this) { CoverViewerLink(transition = this, openState = open) }
        val covered =
            if (isOpen) {
                Modifier.clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
            } else {
                Modifier
            }

        CompositionLocalProvider(LocalCoverViewerLink provides link) {
            Box {
                Box(modifier = covered) { content() }

                transition.AnimatedVisibility(visible = { shown -> shown }, enter = fadeIn(), exit = fadeOut()) {
                    LightStatusIcons()
                    viewer()
                }
            }
        }
    }
}

// The scrim is dark under the status bar, whatever the theme: its icons are light while the cover is open.
@Composable
private fun LightStatusIcons() {
    val view = LocalView.current

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val hasDarkIcons = controller?.isAppearanceLightStatusBars

        controller?.isAppearanceLightStatusBars = false

        onDispose {
            if (hasDarkIcons != null) controller.isAppearanceLightStatusBars = hasDarkIcons
        }
    }
}
