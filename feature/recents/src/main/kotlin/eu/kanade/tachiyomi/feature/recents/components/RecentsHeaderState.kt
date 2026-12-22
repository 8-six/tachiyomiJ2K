package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember

/** The search text and title fold that the four Recents modes share, so switching mode keeps both. */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
class RecentsHeaderState(
    val field: TextFieldState,
    val topBar: TopAppBarState,
) {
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

    return remember(field, topBar) { RecentsHeaderState(field = field, topBar = topBar) }
}
