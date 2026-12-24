package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Ends the typing in a search field that was sent: closes the on-screen keyboard to show the results. With a real
 * keyboard the field keeps the focus, or Android hands it to the first button, whose tooltip then stays open.
 */
@Composable
fun rememberTypingEnd(): () -> Unit {
    val focusManager = LocalFocusManager.current
    val inputMode = LocalInputModeManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    return remember(focusManager, inputMode, keyboard) {
        {
            if (inputMode.inputMode == InputMode.Keyboard) keyboard?.hide() else focusManager.clearFocus()
        }
    }
}
