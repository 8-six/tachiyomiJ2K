package eu.kanade.tachiyomi.feature.manga.overlays

import android.app.Activity
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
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
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun EntryCoverHost(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    viewer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val link = remember { CoverViewerLink(isOpen) }
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val dismiss = rememberUpdatedState(onDismiss)

    // Counts the gestures let go, each of which sends the cover back where it was.
    var cancelled by remember { mutableIntStateOf(0) }

    LaunchedEffect(isOpen, cancelled) {
        if (isOpen) link.isAway = true

        link.shown.animateTo(targetValue = if (isOpen) 1f else 0f, animationSpec = spatial)
        link.isAway = isOpen
    }

    PredictiveBackHandler(enabled = isOpen) { gesture ->
        var isCommitted = false

        try {
            gesture.collect { event -> link.shown.snapTo(1f - event.progress) }
            isCommitted = true
            dismiss.value()
        } finally {
            if (!isCommitted) cancelled++
        }
    }

    val covered =
        if (isOpen) {
            Modifier.clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
        } else {
            Modifier
        }

    CompositionLocalProvider(LocalCoverViewerLink provides link) {
        Box(modifier = modifier) {
            Box(modifier = covered) { content() }

            if (isOpen || link.isAway) {
                LightStatusIcons()
                viewer()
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
