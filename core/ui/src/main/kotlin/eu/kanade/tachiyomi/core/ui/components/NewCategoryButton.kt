package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import eu.kanade.tachiyomi.core.ui.R

/**
 * J2K's "New category" on its category sheet: it asks for a name that isn't blank or one of [taken], ignoring case,
 * and hands it to [onCreate].
 */
@Suppress("UnstableCollections") // The names come from the dialog's rows and change with them.
@Composable
fun NewCategoryButton(
    taken: List<String>,
    onCreate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    TextButton(onClick = { isOpen = true }, modifier = modifier) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
        Text(text = stringResource(R.string.ui_new_category))
    }

    if (isOpen) {
        NewCategoryDialog(
            taken = taken,
            onCreate = { name ->
                isOpen = false
                onCreate(name)
            },
            onDismiss = { isOpen = false },
        )
    }
}

@Suppress("UnstableCollections") // The names come from the dialog's rows and change with them.
@Composable
private fun NewCategoryDialog(
    taken: List<String>,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val isTaken = taken.any { other -> other.equals(name.trim(), ignoreCase = true) }
    val isSavable = name.isNotBlank() && !isTaken

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.ui_new_category)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { value -> name = value },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                label = { Text(text = stringResource(R.string.ui_category_name)) },
                supportingText =
                    if (isTaken) {
                        { Text(text = stringResource(R.string.ui_category_exists)) }
                    } else {
                        null
                    },
                isError = isTaken,
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (isSavable) onCreate(name.trim()) }),
            )

            SideEffect(focus) { focus.requestFocus() }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name.trim()) }, enabled = isSavable) {
                Text(text = stringResource(R.string.ui_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}
