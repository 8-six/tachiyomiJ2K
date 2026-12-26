package eu.kanade.tachiyomi.feature.extensions.overlays

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.RepoEditor
import eu.kanade.tachiyomi.feature.extensions.state.RepoError
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent

const val REPO_URL_FIELD_TAG = "repo_url_field"
const val REPO_SAVE_TAG = "repo_save"
const val REPO_DELETE_TAG = "repo_delete"

/**
 * J2K edits a store in its row; here a dialog holds the URL, shows why it was refused under the field, and spins
 * while the index is read. An edited store also offers Delete, as J2K's row does while it is edited.
 */
@Composable
internal fun RepoEditDialog(
    editor: RepoEditor,
    onEvent: (ReposEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    val isPlugin = editor.kind == RepoKind.PLUGIN
    val title =
        when {
            editor.original != null && isPlugin -> R.string.repos_edit_plugin
            editor.original != null -> R.string.repos_edit
            isPlugin -> R.string.repos_add_plugin
            else -> R.string.repos_add
        }

    TachiAlertDialog(
        onDismissRequest = { onEvent(ReposEvent.EditDismissed) },
        modifier = modifier,
        title = { Text(text = stringResource(title)) },
        text = {
            UrlField(editor = editor, onEvent = onEvent, modifier = Modifier.focusRequester(focus))

            SideEffect(focus) { focus.requestFocus() }
        },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(ReposEvent.EditSaved) },
                enabled = !editor.isSaving,
                modifier = Modifier.testTag(REPO_SAVE_TAG),
            ) {
                Text(text = stringResource(R.string.repos_save))
            }
        },
        dismissButton = {
            // Material arranges the dismiss actions from the dialog's end, so Cancel comes first in code to sit to
            // the right of Delete, keeping the usual Delete, Cancel, Save order. Each action emitted here is its own
            // child of the dialog's FlowRow, with the dialog's spacing and a wrap of its own; a Row would glue them
            // together without a gap.
            TachiTextButton(onClick = { onEvent(ReposEvent.EditDismissed) }, enabled = !editor.isSaving) {
                Text(text = stringResource(R.string.extensions_cancel))
            }

            if (editor.original != null) {
                TachiTextButton(
                    onClick = { onEvent(ReposEvent.RemoveClicked) },
                    enabled = !editor.isSaving,
                    modifier = Modifier.testTag(REPO_DELETE_TAG),
                ) {
                    Text(text = stringResource(R.string.repos_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        },
    )
}

@Composable
private fun UrlField(
    editor: RepoEditor,
    onEvent: (ReposEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = editor.error

    TachiTextField(
        value = editor.text,
        onValueChange = { text -> onEvent(ReposEvent.TextChanged(text)) },
        modifier = modifier.testTag(REPO_URL_FIELD_TAG),
        enabled = !editor.isSaving,
        label = { Text(text = stringResource(R.string.repos_url)) },
        placeholder = { Text(text = "https://") },
        singleLine = true,
        isError = error != null,
        supportingText = {
            when {
                editor.isSaving -> Text(text = stringResource(R.string.repos_checking))
                error != null -> Text(text = stringResource(error.message()))
                else -> Unit
            }
        },
        trailingIcon =
            if (editor.isSaving) {
                { TachiLoadingIndicator(modifier = Modifier.size(24.dp)) }
            } else {
                null
            },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onEvent(ReposEvent.EditSaved) }),
    )
}

private fun RepoError.message(): Int =
    when (this) {
        RepoError.BLANK -> R.string.repos_error_blank
        RepoError.INVALID -> R.string.repos_error_invalid
        RepoError.DUPLICATE -> R.string.repos_error_duplicate
        RepoError.UNREACHABLE -> R.string.repos_error_unreachable
    }
