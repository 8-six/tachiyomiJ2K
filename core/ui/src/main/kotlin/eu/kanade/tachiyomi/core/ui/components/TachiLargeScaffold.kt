package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll

/** A page under J2K's big title, which folds into the toolbar as the page scrolls. */
@Suppress("LongParameterList") // The slots of the Material scaffold and its top bar.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiLargeScaffold(
    title: String,
    navigationIcon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = rememberFoldingScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TachiPageHeader(
                title = title,
                scrollBehavior = scrollBehavior,
                navigationIcon = navigationIcon,
                actions = actions,
            )
        },
        snackbarHost = snackbarHost,
        content = content,
    )
}

// Material folds the bar before the content gets the drag, so a page that fits would lose its title for nothing. As in
// J2K, the bar only folds once the content itself has moved.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberFoldingScrollBehavior(): TopAppBarScrollBehavior {
    val state = rememberTopAppBarState()
    val hasContentMoved = remember { mutableStateOf(false) }
    val material =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
            state = state,
            // A bar restored folded must still unfold.
            canScroll = { hasContentMoved.value || state.heightOffset < 0f },
        )

    return remember(material) { FollowingScrollBehavior(material = material, hasContentMoved = hasContentMoved) }
}

@OptIn(ExperimentalMaterial3Api::class)
private class FollowingScrollBehavior(
    private val material: TopAppBarScrollBehavior,
    private val hasContentMoved: MutableState<Boolean>,
) : TopAppBarScrollBehavior by material {
    override val nestedScrollConnection: NestedScrollConnection =
        object : NestedScrollConnection by material.nestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (consumed.y != 0f) hasContentMoved.value = true

                return material.nestedScrollConnection.onPostScroll(consumed, available, source)
            }
        }
}
