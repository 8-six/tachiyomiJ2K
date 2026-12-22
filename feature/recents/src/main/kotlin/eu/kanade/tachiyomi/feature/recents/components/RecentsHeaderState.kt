package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter

/** The search text, title fold and chip rows that the Recents modes share, so switching mode keeps them. */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
class RecentsHeaderState(
    val field: TextFieldState,
    val topBar: TopAppBarState,
    val tabsScroll: ScrollState,
) {
    /** The type chip the last loaded mode showed, for the next one to show while it loads; null hides the row. */
    var kindFilter: RecentsKindFilter? by mutableStateOf(null)
        internal set

    fun reset() {
        field.clearText()
        topBar.heightOffset = 0f
        topBar.contentOffset = 0f
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberRecentsHeaderState(): RecentsHeaderState {
    val field = rememberTextFieldState()
    val topBar = rememberTopAppBarState()
    val tabsScroll = rememberScrollState()

    return remember(field, topBar, tabsScroll) {
        RecentsHeaderState(field = field, topBar = topBar, tabsScroll = tabsScroll)
    }
}
