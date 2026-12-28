package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.feature.recents.R
import kotlinx.coroutines.flow.drop

/** The search of a page. The field owns the text, so typing never waits for the state. */
@Composable
internal fun RecentsSearchBar(
    query: String,
    hint: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val field = rememberTextFieldState(query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.drop(1).collect { text -> latestOnQueryChange(text) }
    }

    TachiSearchBar(
        field = field,
        hint = hint,
        clearLabel = stringResource(R.string.recents_search_clear),
        onSearch = rememberTypingEnd(),
        modifier = modifier,
        actions = actions,
    )
}
