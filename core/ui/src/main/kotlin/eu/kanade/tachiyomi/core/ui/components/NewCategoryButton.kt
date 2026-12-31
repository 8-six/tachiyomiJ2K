package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.R

// The width a checkbox takes in a row.
private val BoxSlot = 24.dp
private val LabelGap = 16.dp

/**
 * J2K's "New category" on its category sheet: it asks for a name that isn't blank or one of [taken], ignoring case,
 * and hands it to [onCreate]. It is a row like the checkbox rows above it: the plus sits where their boxes do, and
 * the label starts where their names do.
 */
@Suppress("UnstableCollections") // The names come from the dialog's rows and change with them.
@Composable
fun NewCategoryButton(
    taken: List<String>,
    onCreate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .clickable(role = Role.Button) { isOpen = true },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(BoxSlot),
        )
        Text(
            text = stringResource(R.string.ui_new_category),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = scaled(LabelGap)),
        )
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

/** Names a new category; a name in [taken] cannot be used again. */
@Suppress("UnstableCollections") // The names come from the dialog's rows and change with them.
@Composable
fun NewCategoryDialog(
    taken: List<String>,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val isTaken = taken.any { other -> other.equals(name.trim(), ignoreCase = true) }
    val isSavable = name.isNotBlank() && !isTaken

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.ui_new_category)) },
        text = {
            TachiTextField(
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
            TachiTextButton(onClick = { onCreate(name.trim()) }, enabled = isSavable) {
                Text(text = stringResource(R.string.ui_create))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}
