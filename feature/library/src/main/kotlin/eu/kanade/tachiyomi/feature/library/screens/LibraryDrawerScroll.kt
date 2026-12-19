package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import kotlin.math.abs

private val HideAfterScroll = 1000.dp

/**
 * J2K hides the filter drawer once the list has scrolled about 1000 dp while it was open, so a long browse
 * is not left under the sheet. The distance counts both ways and starts again each time the drawer opens.
 */
@Composable
internal fun rememberDrawerHideOnScroll(
    stage: LibraryDrawerStage,
    onHide: () -> Unit,
): NestedScrollConnection {
    val limit = with(LocalDensity.current) { HideAfterScroll.toPx() }
    val currentStage by rememberUpdatedState(stage)
    val currentHide by rememberUpdatedState(onHide)

    return remember(limit) {
        object : NestedScrollConnection {
            private var travelled = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // The open options scroll inside the drawer, which must not count as the list scrolling.
                if (currentStage == LibraryDrawerStage.HIDDEN || currentStage == LibraryDrawerStage.OPTIONS) {
                    travelled = 0f
                } else {
                    travelled += abs(consumed.y)

                    if (travelled > limit) {
                        travelled = 0f
                        currentHide()
                    }
                }

                return Offset.Zero
            }
        }
    }
}
