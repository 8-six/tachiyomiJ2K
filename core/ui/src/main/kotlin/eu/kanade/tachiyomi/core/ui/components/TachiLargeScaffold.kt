package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * A page under J2K's big title, which folds into the toolbar as the page scrolls. The toolbar takes the color of a bar
 * over the scrolled page unless [isBarTinted] is off, for a page with its own search card under it, as on the tabs.
 */
@Suppress("LongParameterList") // The slots of the Material scaffold and its top bar.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiLargeScaffold(
    title: String,
    navigationIcon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    isBarTinted: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val collapse = remember(scrollBehavior) { CollapseWhenScrollable(scrollBehavior.nestedScrollConnection) }

    TachiScaffold(
        modifier = modifier.nestedScroll(collapse),
        topBar = {
            TachiPageHeader(
                title = title,
                scrollBehavior = scrollBehavior,
                navigationIcon = navigationIcon,
                actions = actions,
                isTinted = isBarTinted,
            )
        },
        snackbarHost = snackbarHost,
        content = content,
    )
}
