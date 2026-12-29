package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.rememberSearchField
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The search of the Recents tab, which [hasBackArrow], and of the history. */
@Suppress("LongParameterList") // The field's text and hint, its arrow and the buttons at its end.
@Composable
internal fun RecentsSearchBar(
    query: String,
    hint: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hasBackArrow: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TachiSearchBar(
        field = rememberSearchField(initialQuery = query, onQueryChange = onQueryChange),
        hint = hint,
        clearLabel = stringResource(UiR.string.ui_clear_search),
        onSearch = rememberTypingEnd(),
        modifier = modifier,
        hasBackArrow = hasBackArrow,
        actions = actions,
    )
}
