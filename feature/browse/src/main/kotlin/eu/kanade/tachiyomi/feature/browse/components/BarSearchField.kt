package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiBarSearchInput
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.feature.browse.R
import kotlinx.coroutines.flow.drop

/** The search that takes the place of a top bar's title once its icon is pressed. */
@Composable
internal fun BarSearchField(
    initialText: String,
    hint: String,
    onTextChange: (String) -> Unit,
    onSearch: () -> Unit,
    tag: String,
) {
    val field = rememberTextFieldState(initialText)
    val endTyping = rememberTypingEnd()
    val focus = remember { FocusRequester() }
    val latestOnTextChange by rememberUpdatedState(onTextChange)

    LaunchedEffect(field) {
        // A search that opens with its words shows results, which the keyboard would cover.
        if (initialText.isEmpty()) focus.requestFocus()

        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { text -> latestOnTextChange(text) }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        TachiBarSearchInput(
            state = field,
            onSearch = {
                endTyping()
                onSearch()
            },
            modifier = Modifier.weight(1f).focusRequester(focus).testTag(tag),
            hint = {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            },
        )

        if (field.text.isNotEmpty()) {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(R.string.browse_search_clear),
                onClick = { field.clearText() },
            )
        }
    }
}
