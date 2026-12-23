package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleStartEffect
import eu.kanade.tachiyomi.feature.library.state.LibraryVisibility

/** Counts this screen in [visibility] while it is started. */
@Composable
internal fun LibraryShownEffect(visibility: LibraryVisibility) {
    LifecycleStartEffect(visibility) {
        visibility.enter()
        onStopOrDispose { visibility.leave() }
    }
}
