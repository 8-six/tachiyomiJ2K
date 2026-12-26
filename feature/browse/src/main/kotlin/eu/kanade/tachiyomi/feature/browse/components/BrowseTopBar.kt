package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.TachiTabHeader
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.feature.browse.R

const val BROWSE_SEARCH_TAG = "browse_search"
const val BROWSE_GLOBAL_SEARCH_TAG = "browse_global_search"

/** The big title of Browse, which scrolls away, and its tabs, which stay. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowseHeader(
    current: BrowsePage,
    hasTabs: Boolean,
    onSelect: (BrowsePage) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
) {
    TachiTabHeader(
        title = stringResource(R.string.browse_title),
        scrollBehavior = scrollBehavior,
        modifier = modifier,
    ) { _ ->
        if (hasTabs) BrowseTabs(current = current, onSelect = onSelect)
    }
}

/**
 * J2K's floating search pill over the sources. Typing filters them; the keyboard's search key or the arrow runs the
 * global search with the text.
 */
@Composable
internal fun BrowseSearchBar(
    field: TextFieldState,
    modifier: Modifier = Modifier,
    onGlobalSearch: ((String) -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val endTyping = rememberTypingEnd()
    val search =
        onGlobalSearch?.let { open ->
            {
                val query = field.text.toString().trim()

                endTyping()

                if (query.isNotEmpty()) open(query)
            }
        }

    TachiSearchBar(
        field = field,
        hint = stringResource(R.string.browse_search),
        clearLabel = stringResource(R.string.browse_search_clear),
        onSearch = search ?: endTyping,
        modifier = modifier,
        fieldModifier = Modifier.testTag(BROWSE_SEARCH_TAG),
        typedActions = {
            if (search != null) {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.global_search_title),
                    onClick = search,
                    modifier = Modifier.testTag(BROWSE_GLOBAL_SEARCH_TAG),
                )
            }
        },
        actions = actions,
    )
}
