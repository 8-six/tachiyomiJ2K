package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiBarSearchInput
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchEvent
import kotlinx.coroutines.flow.drop
import eu.kanade.tachiyomi.core.ui.R as UiR

const val GLOBAL_SEARCH_FIELD_TAG = "global_search_field"

/** J2K's global search toolbar: back and the search field, which runs on the keyboard's search key. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GlobalSearchTopBar(
    query: String,
    searchText: String,
    onEvent: (GlobalSearchEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTopBar(
        // A history entry or a submit replaces the query, so the field starts again from it.
        title = { key(query) { GlobalSearchInput(initialText = searchText, onEvent = onEvent) } },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun GlobalSearchInput(
    initialText: String,
    onEvent: (GlobalSearchEvent) -> Unit,
) {
    val field = rememberTextFieldState(initialText)
    val endTyping = rememberTypingEnd()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val inputMode = LocalInputModeManager.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(field) {
        // An empty search waits for typing. One that runs shows its results with the keyboard closed, also the one
        // the screen it came from had open; a real keyboard goes on in this field, which replaced the one sent.
        if (initialText.isBlank() || inputMode.inputMode == InputMode.Keyboard) focus.requestFocus()

        if (initialText.isNotBlank()) {
            endTyping()
            keyboard?.hide()
        }

        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { text -> latestOnEvent(GlobalSearchEvent.SearchTextChanged(text)) }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        TachiBarSearchInput(
            state = field,
            onSearch = {
                endTyping()
                onEvent(GlobalSearchEvent.SearchSubmitted)
            },
            modifier = Modifier.weight(1f).focusRequester(focus).testTag(GLOBAL_SEARCH_FIELD_TAG),
            hint = {
                Text(
                    text = stringResource(R.string.global_search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            },
        )

        if (field.text.isNotEmpty()) {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(UiR.string.ui_clear_search),
                onClick = { field.clearText() },
            )
        }
    }
}
