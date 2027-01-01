package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import eu.kanade.tachiyomi.core.ui.components.rememberSearchField
import eu.kanade.tachiyomi.feature.library.components.LibrarySearchStart
import eu.kanade.tachiyomi.feature.library.components.LibrarySearchTermEraser
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchInsert
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchOption
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.searchBuilderState

/** The library's search: its text, whether it is open, and the terms that are put in it. */
@Stable
internal class LibrarySearchState(
    val field: TextFieldState,
) {
    val interactionSource = MutableInteractionSource()
    val eraser = LibrarySearchTermEraser()

    /** Bumped to move the focus into the field. */
    var focusRequest by mutableIntStateOf(0)
        private set

    fun insert(insert: LibrarySearchInsert) {
        eraser.insert(field = field, insert = insert)
        focusRequest++
    }
}

@Composable
internal fun rememberLibrarySearch(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
): LibrarySearchState {
    val field =
        rememberSearchField(initialQuery = state.searchQuery) { query ->
            onEvent(LibraryEvent.SearchQueryChanged(query))
        }

    return remember(field) { LibrarySearchState(field) }
}

/** Whether the search is in use: the filters step aside then. */
@Composable
internal fun LibrarySearchState.isOpen(): Boolean {
    val isFocused by interactionSource.collectIsFocusedAsState()

    return isFocused || field.text.isNotEmpty()
}

/** The last searches and the shortcuts, over the library while the search is open and empty. */
@Composable
internal fun LibrarySearchStartHost(
    search: LibrarySearchState,
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onBuilderOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFocused by search.interactionSource.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current
    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = isFocused && search.field.text.isEmpty(),
        modifier = modifier,
        enter = fadeIn(motion.fastEffectsSpec()),
        exit = fadeOut(motion.fastEffectsSpec()),
    ) {
        LibrarySearchStart(
            history = state.searchHistory,
            options = state.searchBuilderState().options,
            onSearch = { query ->
                search.field.setTextAndPlaceCursorAtEnd(query)
                onEvent(LibraryEvent.SearchSubmitted(query))
                focusManager.clearFocus()
            },
            onHistoryRemove = { query -> onEvent(LibraryEvent.SearchHistoryRemoved(query)) },
            onHistoryClear = { onEvent(LibraryEvent.SearchHistoryCleared) },
            onOptionPick = { option ->
                // The others take a value that the builder asks for.
                if (option.kind == LibrarySearchOption.Kind.TEXT) {
                    search.insert(LibrarySearchInsert.text(option))
                } else {
                    onBuilderOpen()
                }
            },
        )
    }
}
