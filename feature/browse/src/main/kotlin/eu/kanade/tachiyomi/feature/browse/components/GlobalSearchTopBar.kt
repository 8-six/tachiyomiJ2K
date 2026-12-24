package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchEvent
import kotlinx.coroutines.flow.drop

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
                contentDescription = stringResource(R.string.browse_back),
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
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(field) {
        // An empty search waits for typing. One that runs shows its results with the keyboard closed, also the one
        // the screen it came from had open.
        if (initialText.isBlank()) {
            focus.requestFocus()
        } else {
            focusManager.clearFocus()
            keyboard?.hide()
        }

        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { text -> latestOnEvent(GlobalSearchEvent.SearchTextChanged(text)) }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            state = field,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = {
                focusManager.clearFocus()
                onEvent(GlobalSearchEvent.SearchSubmitted)
            },
            modifier = Modifier.weight(1f).focusRequester(focus).testTag(GLOBAL_SEARCH_FIELD_TAG),
            decorator = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (field.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.global_search_hint),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    innerTextField()
                }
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
