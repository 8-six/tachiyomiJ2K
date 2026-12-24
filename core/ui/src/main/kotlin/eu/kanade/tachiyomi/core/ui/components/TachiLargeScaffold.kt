package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Material's 152 dp leaves a hole between the toolbar and the title.
private val ExpandedHeight = 112.dp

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
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val collapse = remember(scrollBehavior) { CollapseWhenScrollable(scrollBehavior.nestedScrollConnection) }

    Scaffold(
        modifier = modifier.nestedScroll(collapse),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                navigationIcon = navigationIcon,
                actions = actions,
                expandedHeight = ExpandedHeight,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = snackbarHost,
        content = content,
    )
}
