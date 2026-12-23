package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/**
 * The field owns the text, so typing never waits for the state. The mode [tab] names gets it when it changes and when
 * that mode opens, as its [query] can be from before.
 */
@Composable
internal fun SyncRecentsSearch(
    tab: RecentsViewTab,
    field: TextFieldState,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val latestQuery by rememberUpdatedState(query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(tab, field) {
        snapshotFlow { field.text.toString() }.collect { text ->
            if (text != latestQuery) latestOnQueryChange(text)
        }
    }
}
