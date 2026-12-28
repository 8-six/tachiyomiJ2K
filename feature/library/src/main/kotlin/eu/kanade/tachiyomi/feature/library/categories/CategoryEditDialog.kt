package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import eu.kanade.tachiyomi.core.data.CategoryDetails
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * J2K's New category and Manage category: the name, which can't be blank or one another category of
 * this kind already uses (ignoring case), and the Download new chapters and global update boxes
 * that [flags] shows.
 */
@Composable
@Suppress("LongParameterList", "LongMethod") // The dialog takes the row, its neighbours, its boxes and both answers.
internal fun CategoryEditDialog(
    editing: CategoryRow?,
    categories: CategoryRows,
    flags: CategoryFlags,
    onConfirm: (String, CategoryFlags, CategoryDetails) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf(editing?.name.orEmpty()) }
    var download by rememberSaveable { mutableStateOf(flags.download) }
    var update by rememberSaveable { mutableStateOf(flags.update) }
    val edited = CategoryFlags(download = download, update = update)
    val original = editing?.details ?: CategoryDetails()
    var parent by rememberSaveable { mutableStateOf(original.parentName) }
    var status by rememberSaveable { mutableIntStateOf(original.trackerStatus) }
    var interval by rememberSaveable { mutableIntStateOf(original.updateInterval) }
    val details = CategoryDetails(parentName = parent, trackerStatus = status, updateInterval = interval)
    var isEdited by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val isBlank = name.isBlank()
    val isTaken = categories.isNameTaken(name = name, exceptId = editing?.id)
    val isUnchanged = name.trim() == editing?.name
    val isSavable = !isBlank && !isTaken && (!isUnchanged || edited != flags || details != original)
    val title = if (editing == null) UiR.string.ui_new_category else R.string.library_manage_category
    val error =
        when {
            isTaken -> stringResource(R.string.library_category_exists)
            isBlank && isEdited -> stringResource(R.string.library_category_blank)
            else -> null
        }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(title)) },
        text = {
            Column {
                CategoryNameField(
                    name = name,
                    error = error,
                    onNameChange = { value ->
                        name = value
                        isEdited = true
                    },
                    onDone = { if (isSavable) onConfirm(name.trim(), edited, details) },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                CategoryFlagBoxes(
                    flags = edited,
                    onChange = { changed ->
                        download = changed.download
                        update = changed.update
                    },
                )
                CategoryDetailPickers(
                    details = details,
                    parents = categories.parentOptions(editing),
                    onChange = { changed ->
                        parent = changed.parentName
                        status = changed.trackerStatus
                        interval = changed.updateInterval
                    },
                )
            }

            SideEffect(focus) { focus.requestFocus() }
        },
        confirmButton = {
            TachiTextButton(onClick = { onConfirm(name.trim(), edited, details) }, enabled = isSavable) {
                Text(text = stringResource(UiR.string.ui_save))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun CategoryNameField(
    name: String,
    error: String?,
    onNameChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTextField(
        value = name,
        onValueChange = onNameChange,
        modifier = modifier,
        label = { Text(text = stringResource(R.string.library_category_name)) },
        supportingText = error?.let { message -> { Text(text = message) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

@Composable
private fun CategoryFlagBoxes(
    flags: CategoryFlags,
    onChange: (CategoryFlags) -> Unit,
) {
    flags.download?.let { flag ->
        CategoryFlagRow(
            label = stringResource(R.string.library_download_new_chapters),
            flag = flag,
            onChange = { next -> onChange(flags.copy(download = next)) },
        )
    }

    flags.update?.let { flag ->
        CategoryFlagRow(
            label = stringResource(R.string.library_include_in_global_update),
            flag = flag,
            onChange = { next -> onChange(flags.copy(update = next)) },
        )
    }
}
