package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.NewCategoryButton
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryCategoryPick

const val ENTRY_CATEGORY_DIALOG_TAG = "entry_category_dialog"

private val DepthIndent = 20.dp

/** J2K's category sheet when the default category setting asks where an added work goes. */
@Composable
internal fun EntryCategoryDialog(
    pick: EntryCategoryPick,
    onPick: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit = {},
) {
    // Categories made here: not there when the dialog opened, and ticked at once, as J2K does.
    var created by rememberSaveable(pick.names, stateSaver = NameSetSaver) { mutableStateOf(emptySet<String>()) }
    val names = pick.names + created
    var selected by rememberSaveable(pick.names, stateSaver = NameSetSaver) { mutableStateOf(pick.selected) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(ENTRY_CATEGORY_DIALOG_TAG),
        title = {
            Text(stringResource(if (pick.isEdit) R.string.entry_edit_categories else R.string.entry_categories))
        },
        confirmButton = {
            TextButton(onClick = { onPick(selected) }) { Text(stringResource(R.string.entry_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.entry_edit_cancel)) }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                names.forEach { name ->
                    val isChecked = name in selected

                    Row(
                        modifier =
                            Modifier
                                .padding(start = DepthIndent * (pick.depths[name] ?: 0))
                                .fillMaxWidth()
                                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                                .toggleable(
                                    value = isChecked,
                                    onValueChange = { isOn ->
                                        selected = if (isOn) selected + name else selected - name
                                    },
                                    role = Role.Checkbox,
                                ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = isChecked, onCheckedChange = null)
                        Text(text = name, modifier = Modifier.padding(start = 16.dp))
                    }
                }

                NewCategoryButton(
                    taken = names,
                    labelSpacing = 16.dp,
                    onCreate = { name ->
                        created = created + name
                        selected = selected + name
                        onCreate(name)
                    },
                )
            }
        },
    )
}
