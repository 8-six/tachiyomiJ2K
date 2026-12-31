package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import eu.kanade.tachiyomi.core.ui.R

/**
 * Names a new category, or gives another name to the one called [name]. The names in [taken] are those of the other
 * categories, which cannot be used again.
 */
@Suppress("UnstableCollections") // The names come from the rows of what opens the dialog and change with them.
@Composable
fun CategoryNameDialog(
    taken: List<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    name: String? = null,
) {
    val field = rememberTextFieldState(name.orEmpty())
    val focus = remember { FocusRequester() }
    val typed = field.text.trim().toString()
    val isTaken = taken.any { other -> other.equals(typed, ignoreCase = true) }
    val isSavable = typed.isNotEmpty() && !isTaken && typed != name

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Text(text = stringResource(if (name == null) R.string.ui_new_category else R.string.ui_rename_category))
        },
        text = {
            TachiTextField(
                state = field,
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                label = { Text(text = stringResource(R.string.ui_category_name)) },
                supportingText =
                    if (isTaken) {
                        { Text(text = stringResource(R.string.ui_category_exists)) }
                    } else {
                        null
                    },
                isError = isTaken,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                onKeyboardAction = { if (isSavable) onConfirm(typed) },
            )

            SideEffect(focus) { focus.requestFocus() }
        },
        confirmButton = {
            TachiTextButton(onClick = { onConfirm(typed) }, enabled = isSavable) {
                Text(text = stringResource(if (name == null) R.string.ui_create else R.string.ui_save))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}
