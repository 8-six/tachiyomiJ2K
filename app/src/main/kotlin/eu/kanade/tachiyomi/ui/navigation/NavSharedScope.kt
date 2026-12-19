package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import eu.kanade.tachiyomi.core.ui.components.LocalTachiAnimatedVisibilityScope

// Gives the screen in this entry the scope it enters and leaves with, so its cover can take part in the transition.
@Composable
internal fun NavSharedScope(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTachiAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current) {
        content()
    }
}
