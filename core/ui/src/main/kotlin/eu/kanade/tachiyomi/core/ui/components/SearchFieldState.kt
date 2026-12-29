package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop

/** The text of a search. The field owns it, so typing never waits for the state, which follows with [onQueryChange]. */
@Composable
fun rememberSearchField(
    initialQuery: String,
    onQueryChange: (String) -> Unit,
): TextFieldState {
    val field = rememberTextFieldState(initialQuery)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { query -> latestOnQueryChange(query) }
    }

    return field
}
