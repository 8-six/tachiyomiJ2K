package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.TachiTabHeader
import eu.kanade.tachiyomi.feature.recents.R

/**
 * The J2K Recents top bar: the big tab title that scrolls away and the floating search card, whose [actions] end
 * with J2K's main overflow when the app gives its [overflowItems].
 */
@Suppress("LongParameterList") // The title, the search field and the card's buttons.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecentsTopBar(
    title: String,
    field: TextFieldState,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    onLibraryUpdate: () -> Unit = {},
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current

    TachiTabHeader(title = title, scrollBehavior = scrollBehavior, modifier = modifier) { place ->
        TachiSearchBar(
            field = field,
            hint = stringResource(R.string.recents_search),
            clearLabel = stringResource(R.string.recents_search_clear),
            onSearch = { focusManager.clearFocus() },
            modifier = place,
            actions = {
                actions()
                overflowItems?.let { items ->
                    RecentsOverflowMenu(onLibraryUpdate = onLibraryUpdate, overflowItems = items)
                }
            },
        )
    }
}
