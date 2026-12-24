package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.ui.cover.CoverFlights
import eu.kanade.tachiyomi.core.ui.cover.LocalCoverFlights
import eu.kanade.tachiyomi.core.ui.cover.LocalSharedCoverSelection
import eu.kanade.tachiyomi.core.ui.cover.SharedCoverSelection
import eu.kanade.tachiyomi.core.ui.cover.drawsCoverFlights

/** Where the pages' covers fly: a moving cover is drawn over the pages, which keep their own motion. */
@Composable
internal fun SharedCoverHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val selection = remember { SharedCoverSelection() }
    val flights = remember { CoverFlights() }

    Box(modifier = modifier.drawsCoverFlights(flights)) {
        CompositionLocalProvider(
            LocalCoverFlights provides flights,
            LocalSharedCoverSelection provides selection,
            content = content,
        )
    }
}
