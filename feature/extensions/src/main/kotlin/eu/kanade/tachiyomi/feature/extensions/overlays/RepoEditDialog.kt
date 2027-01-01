package eu.kanade.tachiyomi.feature.extensions.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.core.ui.components.focusOnOpen
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.RepoEditor
import eu.kanade.tachiyomi.feature.extensions.state.RepoError
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

const val REPO_URL_FIELD_TAG = "repo_url_field"
const val REPO_SAVE_TAG = "repo_save"

/**
 * J2K edits a repository in its row; here a dialog holds the URL, shows why it was refused under the field, and spins
 * while the index is read. A new repository also says what it lists.
 */
@Composable
internal fun RepoEditDialog(
    editor: RepoEditor,
    onEvent: (ReposEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isNew = editor.original == null

    TachiAlertDialog(
        onDismissRequest = { onEvent(ReposEvent.EditDismissed) },
        modifier = modifier,
        title = { Text(text = stringResource(if (isNew) R.string.repos_add else UiR.string.ui_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(scaled(12.dp))) {
                if (isNew) KindField(editor = editor, onEvent = onEvent)

                UrlField(editor = editor, onEvent = onEvent, modifier = Modifier.focusOnOpen())
            }
        },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(ReposEvent.EditSaved) },
                enabled = !editor.isSaving,
                modifier = Modifier.testTag(REPO_SAVE_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_save))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = { onEvent(ReposEvent.EditDismissed) }, enabled = !editor.isSaving) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}

// A repository lists manga extensions or novel plugins, and only its owner knows which before it is read.
@Composable
private fun KindField(
    editor: RepoEditor,
    onEvent: (ReposEvent) -> Unit,
) {
    val kinds = RepoKind.entries

    TachiChoiceButtons(
        options = kinds.map { kind -> stringResource(kind.label()) },
        selected = kinds.indexOf(editor.kind),
        onSelect = { index -> if (!editor.isSaving) onEvent(ReposEvent.KindPicked(kinds[index])) },
        margin = 0.dp,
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
        modifier = modifier.fillMaxWidth().testTag(REPO_URL_FIELD_TAG),
        enabled = !editor.isSaving,
        label = { Text(text = stringResource(R.string.repos_url)) },
        placeholder = { Text(text = "https://") },
        singleLine = true,
        isError = error != null,
        supportingText = {
            when {
                editor.isSaving -> Text(text = stringResource(R.string.repos_checking))
                error != null -> Text(text = stringResource(error.message()))
                else -> Text(text = stringResource(editor.kind.hint()))
            }
        },
        trailingIcon =
            if (editor.isSaving) {
                { TachiLoadingIndicator(modifier = Modifier.size(24.dp)) }
            } else {
                null
            },
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onDone = { onEvent(ReposEvent.EditSaved) }),
    )
}

private fun RepoKind.label(): Int =
    when (this) {
        RepoKind.EXTENSION -> R.string.extensions_kind_manga
        RepoKind.PLUGIN -> R.string.extensions_kind_novel
    }

private fun RepoKind.hint(): Int =
    when (this) {
        RepoKind.EXTENSION -> R.string.repos_hint_extensions
        RepoKind.PLUGIN -> R.string.repos_hint_plugins
    }

private fun RepoError.message(): Int =
    when (this) {
        RepoError.BLANK -> R.string.repos_error_blank
        RepoError.INVALID -> R.string.repos_error_invalid
        RepoError.DUPLICATE -> R.string.repos_error_duplicate
        RepoError.UNREACHABLE -> R.string.repos_error_unreachable
    }
