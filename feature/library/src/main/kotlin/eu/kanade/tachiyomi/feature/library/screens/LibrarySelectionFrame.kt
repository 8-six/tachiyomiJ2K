package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarHidden
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionReveal
import eu.kanade.tachiyomi.feature.library.components.LibrarySelectionActions
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

/**
 * The library's tab with the actions on the picked works at the bottom, in the place of the tabs. What rests on the
 * tabs in [content] rests on the actions while they are there.
 */
@Composable
internal fun LibrarySelectionFrame(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var actionsHeight by remember { mutableIntStateOf(0) }
    val tabsRoom = LocalBottomBarPadding.current
    val actionsRoom = with(LocalDensity.current) { actionsHeight.toDp() }
    val room by animateDpAsState(
        targetValue = if (state.isSelecting) actionsRoom.coerceAtLeast(tabsRoom) else tabsRoom,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "library bottom room",
    )
    val isSelecting = state.isSelecting
    val tabsHidden = LocalBottomBarHidden.current

    Box(modifier = modifier) {
        CompositionLocalProvider(
            LocalBottomBarPadding provides room.coerceAtLeast(0.dp),
            // The actions stay while the list scrolls.
            LocalBottomBarHidden provides { if (isSelecting) 0f else tabsHidden() },
        ) {
            content()
        }

        TachiSelectionReveal(
            selection = state.takeIf { it.isSelecting },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) { shown ->
            LibrarySelectionActions(
                state = shown,
                onEvent = onEvent,
                modifier = Modifier.onSizeChanged { size -> actionsHeight = size.height },
            )
        }
    }
}
