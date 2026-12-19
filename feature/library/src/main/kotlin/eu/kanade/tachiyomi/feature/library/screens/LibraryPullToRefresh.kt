package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

internal const val LIBRARY_PULL_INDICATOR_TAG = "library_pull_indicator"

/**
 * J2K's pull to update. Put it outside the top bar's nested scroll, so a pull down first expands the collapsed
 * bar and only then pulls the indicator. J2K hides the spinner as soon as the pull lets go.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal fun Modifier.libraryPullToRefresh(
    state: PullToRefreshState,
    isEnabled: Boolean,
    isRefreshing: Boolean,
    onEvent: (LibraryEvent) -> Unit,
): Modifier =
    pullToRefresh(
        isRefreshing = isRefreshing,
        state = state,
        enabled = isEnabled,
        onRefresh = { onEvent(LibraryEvent.UpdateRequested) },
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryPullIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    PullToRefreshDefaults.Indicator(
        state = state,
        isRefreshing = isRefreshing,
        modifier = modifier.testTag(LIBRARY_PULL_INDICATOR_TAG),
    )
}
