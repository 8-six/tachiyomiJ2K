package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/**
 * The field owns the text so typing never waits for the state; the state follows it. An empty field takes
 * the query the state restored, and a field kept from another mode sends its text to this one.
 */
@Composable
internal fun SyncRecentsSearch(
    field: TextFieldState,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val latestQuery by rememberUpdatedState(query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(field) {
        if (field.text.isEmpty()) field.setTextAndPlaceCursorAtEnd(latestQuery)

        snapshotFlow { field.text.toString() }.collect { text ->
            if (text != latestQuery) latestOnQueryChange(text)
        }
    }
}
