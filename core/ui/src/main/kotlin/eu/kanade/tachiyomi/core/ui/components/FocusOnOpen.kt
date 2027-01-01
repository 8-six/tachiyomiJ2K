package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

/** Takes the focus as it shows, for the field that a dialog opens to type in. */
@Composable
fun Modifier.focusOnOpen(): Modifier {
    val focus = remember { FocusRequester() }

    SideEffect(focus) { focus.requestFocus() }

    return focusRequester(focus)
}
