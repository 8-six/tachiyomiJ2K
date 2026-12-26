package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiTitleTabs
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** The tag of a tab of Browse. */
fun browseTabTag(page: BrowsePage): String = "browse_tab_${page.name.lowercase()}"

@Composable
internal fun BrowseTabs(
    current: BrowsePage,
    onSelect: (BrowsePage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = BrowsePage.entries

    TachiTitleTabs(
        titles = pages.map { page -> stringResource(page.title) },
        selected = current.ordinal,
        onSelect = { index -> onSelect(pages[index]) },
        modifier = modifier,
        tabModifier = { index -> Modifier.testTag(browseTabTag(pages[index])) },
    )
}

/** Each [request] is answered at once, so the next one is seen even while the pages still move. */
@Composable
internal fun BrowsePageRequestEffect(
    request: BrowsePageRequest?,
    pager: PagerState,
    onHandle: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val handle by rememberUpdatedState(onHandle)

    SideEffect(request) {
        if (request != null) {
            val isLeaving = request == BrowsePageRequest.TOGGLE && pager.targetPage != BrowsePage.SOURCES.ordinal
            val page = if (isLeaving) BrowsePage.SOURCES else BrowsePage.EXTENSIONS

            handle()
            scope.launch { pager.animateScrollToPage(page.ordinal) }
        }
    }
}

/** Calls [onChange] as another page comes to rest. */
@Composable
internal fun BrowsePageChangeEffect(
    pager: PagerState,
    onChange: () -> Unit,
) {
    val latestOnChange by rememberUpdatedState(onChange)

    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { latestOnChange() } }
}
