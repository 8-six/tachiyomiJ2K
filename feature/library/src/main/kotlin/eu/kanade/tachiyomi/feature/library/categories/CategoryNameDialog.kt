package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.library.R

/**
 * J2K's New category and Manage category name field: a blank name or one another category of this
 * kind already uses (ignoring case) cannot be saved, and the field says why.
 */
@Composable
internal fun CategoryNameDialog(
    editing: CategoryRow?,
    categories: CategoryRows,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf(editing?.name.orEmpty()) }
    var isEdited by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val isBlank = name.isBlank()
    val isTaken = categories.isNameTaken(name = name, exceptId = editing?.id)
    val isUnchanged = name.trim() == editing?.name
    val isSavable = !isBlank && !isTaken && !isUnchanged
    val error =
        when {
            isTaken -> stringResource(R.string.library_category_exists)
            isBlank && isEdited -> stringResource(R.string.library_category_blank)
            else -> null
        }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Text(
                text =
                    stringResource(
                        if (editing == null) R.string.library_new_category else R.string.library_manage_category,
                    ),
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { value ->
                    name = value
                    isEdited = true
                },
                modifier = Modifier.focusRequester(focus),
                label = { Text(text = stringResource(R.string.library_category_name)) },
                supportingText = error?.let { message -> { Text(text = message) } },
                isError = error != null,
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (isSavable) onConfirm(name.trim()) }),
            )
            SideEffect(focus) { focus.requestFocus() }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()) }, enabled = isSavable) {
                Text(text = stringResource(R.string.library_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}
