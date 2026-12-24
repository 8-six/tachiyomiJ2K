package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.ui.cover.LocalSharedCoverSelection
import eu.kanade.tachiyomi.core.ui.cover.LocalSharedCoverTransition
import eu.kanade.tachiyomi.core.ui.cover.SharedCoverSelection

/** The transition the pages' covers move in: a moving cover is drawn over the pages, which keep their own motion. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun SharedCoverHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val selection = remember { SharedCoverSelection() }

    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(
            LocalSharedCoverTransition provides this@SharedTransitionLayout,
            LocalSharedCoverSelection provides selection,
            content = content,
        )
    }
}
