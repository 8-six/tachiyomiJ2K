package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import kotlinx.coroutines.flow.drop

const val SOURCE_SEARCH_TAG = "source_search"
const val SOURCE_WEBVIEW_TAG = "source_webview"

// J2K LocalSource.HELP_URL.
private const val LOCAL_SOURCE_HELP_URL = "https://mihon.app/docs/guides/local-source/"

/**
 * J2K's browse source toolbar: the source name, a search that runs on the keyboard's search key, the grid or list
 * toggle and the source's settings.
 */
@Suppress("CognitiveComplexMethod") // One flat branch per J2K toolbar action.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourceTopBar(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTopBar(
        title = {
            if (state.isSearchOpen) {
                // A history entry or a submit replaces the query, so the field starts again from it.
                key(state.query) { SourceSearchInput(initialText = state.searchText, onEvent = onEvent) }
            } else {
                Text(text = state.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.browse_back),
                onClick = onBack,
            )
        },
        actions = {
            // One X at a time: with words typed it is the field's, which clears them; this one closes an empty search.
            if (state.isSearchOpen) {
                if (state.searchText.isEmpty()) {
                    TachiIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.source_search_close),
                        onClick = { onEvent(SourceEvent.SearchClosed) },
                    )
                }
            } else if (!state.isUnavailable) {
                TachiIconButton(
                    icon = Icons.Default.Search,
                    contentDescription = stringResource(R.string.source_search_open),
                    onClick = { onEvent(SourceEvent.SearchOpened) },
                )
            }

            if (!state.isUnavailable) DisplayToggle(isList = state.display.isList, onEvent = onEvent)

            // J2K's Open in WebView: the source's site, to log in or pass a check before the list loads.
            if (state.webUrl != null && !state.isSearchOpen) {
                TachiTooltip(label = stringResource(R.string.source_open_in_webview)) {
                    IconButton(
                        onClick = { onEvent(SourceEvent.WebViewOpened) },
                        modifier = Modifier.size(TachiTokens.TouchTarget).testTag(SOURCE_WEBVIEW_TAG),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_open_in_webview_24dp),
                            contentDescription = stringResource(R.string.source_open_in_webview),
                            modifier = Modifier.size(TachiTokens.Icon),
                        )
                    }
                }
            }

            // J2K's "Local source guide", only on the local source.
            if (state.isLocal && !state.isSearchOpen) LocalSourceHelpButton()

            if (state.isConfigurable) {
                TachiIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.browse_settings),
                    onClick = onSettingsClick,
                )
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun LocalSourceHelpButton() {
    val uriHandler = LocalUriHandler.current

    TachiTooltip(label = stringResource(R.string.source_local_help_guide)) {
        IconButton(
            onClick = { uriHandler.openUri(LOCAL_SOURCE_HELP_URL) },
            modifier = Modifier.size(TachiTokens.TouchTarget),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_source_help_outline_24dp),
                contentDescription = stringResource(R.string.source_local_help_guide),
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}

@Composable
private fun DisplayToggle(
    isList: Boolean,
    onEvent: (SourceEvent) -> Unit,
) {
    TachiTooltip(label = stringResource(if (isList) R.string.source_display_grid else R.string.source_display_list)) {
        IconButton(
            onClick = { onEvent(SourceEvent.DisplayModeToggled) },
            modifier = Modifier.size(TachiTokens.TouchTarget),
        ) {
            Icon(
                painter = painterResource(if (isList) R.drawable.ic_view_module_24dp else R.drawable.ic_view_list_24dp),
                contentDescription =
                    stringResource(if (isList) R.string.source_display_grid else R.string.source_display_list),
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}

@Composable
private fun SourceSearchInput(
    initialText: String,
    onEvent: (SourceEvent) -> Unit,
) {
    val field = rememberTextFieldState(initialText)
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(field) {
        // A search that opens with its words shows results, which the keyboard would cover.
        if (initialText.isEmpty()) focus.requestFocus()

        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { text -> latestOnEvent(SourceEvent.SearchTextChanged(text)) }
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
                onEvent(SourceEvent.SearchSubmitted)
            },
            modifier = Modifier.weight(1f).focusRequester(focus).testTag(SOURCE_SEARCH_TAG),
            decorator = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (field.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.source_search_hint),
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
