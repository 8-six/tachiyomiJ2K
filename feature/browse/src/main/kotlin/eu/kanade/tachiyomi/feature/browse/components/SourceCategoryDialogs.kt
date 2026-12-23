package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryPage
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryState

const val SOURCE_CATEGORY_NAME_TAG = "source_category_name"

private val ListMaxHeight = 360.dp

/** J2K's `SourceCategoriesDialog`: picks the category a list is limited to, and manages the categories. */
@Composable
internal fun SourceCategoryDialogs(
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    when (val page = state.page) {
        null -> {}

        SourceCategoryPage.Picker -> {
            PickerDialog(state = state, onEvent = onEvent)
        }

        SourceCategoryPage.Manager -> {
            ManagerDialog(state = state, onEvent = onEvent)
        }

        SourceCategoryPage.Naming -> {
            NameDialog(state = state, onEvent = onEvent)
        }

        is SourceCategoryPage.Editing -> {
            MembersDialog(page = page, state = state, onEvent = onEvent)
        }

        is SourceCategoryPage.Deleting -> {
            DeleteDialog(name = page.name, onEvent = onEvent)
        }
    }
}

@Composable
private fun PickerDialog(
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceCategoryEvent.Dismissed) },
        title = { Text(text = stringResource(R.string.source_category_title)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = ListMaxHeight)) {
                items(items = listOf("") + state.names) { name ->
                    DialogRow(
                        label = name.ifEmpty { stringResource(R.string.source_category_none) },
                        modifier =
                            Modifier.selectable(
                                selected = name == state.active,
                                role = Role.RadioButton,
                                onClick = { onEvent(SourceCategoryEvent.Picked(name)) },
                            ),
                        control = { RadioButton(selected = name == state.active, onClick = null) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(SourceCategoryEvent.ManagerOpened) }) {
                Text(text = stringResource(R.string.source_category_edit))
            }
        },
        dismissButton = { CancelButton(onEvent = onEvent) },
    )
}

@Composable
private fun ManagerDialog(
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceCategoryEvent.Dismissed) },
        title = { Text(text = stringResource(R.string.source_categories)) },
        text = {
            if (state.names.isEmpty()) {
                Text(text = stringResource(R.string.source_categories_summary))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = ListMaxHeight)) {
                    items(items = state.names) { name ->
                        DialogRow(
                            label = name,
                            modifier = Modifier.clickable { onEvent(SourceCategoryEvent.EditClicked(name)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(SourceCategoryEvent.NewClicked) }) {
                Text(text = stringResource(R.string.source_category_new))
            }
        },
        dismissButton = { CancelButton(onEvent = onEvent) },
    )
}

@Composable
private fun NameDialog(
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    val isTaken = name.trim() in state.names

    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceCategoryEvent.Dismissed) },
        title = { Text(text = stringResource(R.string.source_category_new)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { text -> name = text },
                label = { Text(text = stringResource(R.string.source_save_name)) },
                isError = isTaken,
                supportingText =
                    if (isTaken) {
                        { Text(text = stringResource(R.string.source_category_taken)) }
                    } else {
                        null
                    },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag(SOURCE_CATEGORY_NAME_TAG),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onEvent(SourceCategoryEvent.Named(name)) },
                enabled = name.isNotBlank() && !isTaken,
            ) {
                Text(text = stringResource(R.string.source_category_next))
            }
        },
        dismissButton = { CancelButton(onEvent = onEvent) },
    )
}

@Composable
private fun MembersDialog(
    page: SourceCategoryPage.Editing,
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceCategoryEvent.Dismissed) },
        title = { Text(text = page.name) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = ListMaxHeight)) {
                items(items = state.sources, key = { source -> source.id }) { source ->
                    val isMember = source.id in page.memberIds

                    DialogRow(
                        label = "${source.name} (${source.language.uppercase()})",
                        modifier =
                            Modifier.toggleable(
                                value = isMember,
                                role = Role.Checkbox,
                                onValueChange = { onEvent(SourceCategoryEvent.MemberToggled(source.id)) },
                            ),
                        control = { Checkbox(checked = isMember, onCheckedChange = null) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(SourceCategoryEvent.Saved) }) {
                Text(text = stringResource(R.string.source_save))
            }
        },
        dismissButton = {
            if (page.isNew) {
                CancelButton(onEvent = onEvent)
            } else {
                TextButton(onClick = { onEvent(SourceCategoryEvent.DeleteClicked) }) {
                    Text(text = stringResource(R.string.source_category_delete))
                }
            }
        },
    )
}

@Composable
private fun DeleteDialog(
    name: String,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceCategoryEvent.Dismissed) },
        title = { Text(text = stringResource(R.string.source_category_delete_title)) },
        text = { Text(text = name) },
        confirmButton = {
            TextButton(onClick = { onEvent(SourceCategoryEvent.DeleteConfirmed) }) {
                Text(text = stringResource(R.string.source_category_delete))
            }
        },
        dismissButton = { CancelButton(onEvent = onEvent) },
    )
}

@Composable
private fun CancelButton(onEvent: (SourceCategoryEvent) -> Unit) {
    TextButton(onClick = { onEvent(SourceCategoryEvent.Dismissed) }) {
        Text(text = stringResource(R.string.source_cancel))
    }
}

@Composable
private fun DialogRow(
    label: String,
    modifier: Modifier = Modifier,
    control: (@Composable () -> Unit)? = null,
) {
    TachiListItem(
        modifier = modifier,
        leadingContent = control,
        colors = ListItemDefaults.colors(containerColor = AlertDialogDefaults.containerColor),
    ) {
        Text(text = label)
    }
}
