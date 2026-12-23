package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleStartEffect
import eu.kanade.tachiyomi.feature.recents.state.RecentsVisibility

/** Counts this screen in [visibility] while it is started. */
@Composable
internal fun RecentsShownEffect(visibility: RecentsVisibility) {
    LifecycleStartEffect(visibility) {
        visibility.enter()
        onStopOrDispose { visibility.leave() }
    }
}
