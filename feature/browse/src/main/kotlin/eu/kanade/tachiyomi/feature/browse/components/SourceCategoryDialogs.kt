package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryPage
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_CATEGORY_NAME_TAG = "source_category_name"

private val ListMaxHeight = 360.dp

/**
 * J2K's `SourceCategoriesDialog`: picks the category a list is limited to, and manages the categories. Its pages share
 * one window, so going from one to the next does not flash the dimming behind it.
 */
@Composable
internal fun SourceCategoryDialogs(
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    val page = state.page ?: return
    // Typed afresh each time the naming page opens.
    var name by rememberSaveable(page == SourceCategoryPage.Naming) { mutableStateOf("") }

    val isTaken = name.trim() in state.names

    TachiAlertDialog(
        onDismissRequest = { onEvent(SourceCategoryEvent.Dismissed) },
        title = { Text(text = pageTitle(page)) },
        text = {
            when (page) {
                SourceCategoryPage.Picker -> PickerList(state = state, onEvent = onEvent)
                SourceCategoryPage.Manager -> ManagerList(state = state, onEvent = onEvent)
                SourceCategoryPage.Naming -> NameField(name = name, isTaken = isTaken) { text -> name = text }
                is SourceCategoryPage.Editing -> MemberList(page = page, state = state, onEvent = onEvent)
                is SourceCategoryPage.Deleting -> Text(text = page.name)
            }
        },
        confirmButton = {
            val isNameUsable = name.isNotBlank() && !isTaken
            val isEnabled = page != SourceCategoryPage.Naming || isNameUsable

            ConfirmButton(page = page, name = name, isEnabled = isEnabled, onEvent = onEvent)
        },
        dismissButton = { DismissButton(page = page, onEvent = onEvent) },
    )
}

@Composable
@ReadOnlyComposable
private fun pageTitle(page: SourceCategoryPage): String =
    when (page) {
        SourceCategoryPage.Picker, SourceCategoryPage.Manager -> stringResource(R.string.source_categories)
        SourceCategoryPage.Naming -> stringResource(UiR.string.ui_new_category)
        is SourceCategoryPage.Editing -> page.name
        is SourceCategoryPage.Deleting -> stringResource(R.string.source_category_delete_title)
    }

@Composable
private fun PickerList(
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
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
                control = { TachiRadioButton(selected = name == state.active) },
            )
        }
    }
}

@Composable
private fun ManagerList(
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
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
}

@Suppress("UnnecessaryLaunchedEffect") // requestFocus needs the field in the tree, so it waits a frame.
@Composable
private fun NameField(
    name: String,
    isTaken: Boolean,
    onNameChange: (String) -> Unit,
) {
    val focus = remember { FocusRequester() }

    LaunchedEffect(focus) { focus.requestFocus() }

    TachiTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text(text = stringResource(R.string.source_save_name)) },
        isError = isTaken,
        supportingText =
            if (isTaken) {
                { Text(text = stringResource(R.string.source_category_taken)) }
            } else {
                null
            },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag(SOURCE_CATEGORY_NAME_TAG),
    )
}

@Composable
private fun MemberList(
    page: SourceCategoryPage.Editing,
    state: SourceCategoryState,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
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
                control = { TachiCheckbox(checked = isMember) },
            )
        }
    }
}

@Composable
private fun ConfirmButton(
    page: SourceCategoryPage,
    name: String,
    isEnabled: Boolean,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    val (label, event) =
        when (page) {
            SourceCategoryPage.Picker -> R.string.source_category_edit to SourceCategoryEvent.ManagerOpened
            SourceCategoryPage.Manager -> UiR.string.ui_new_category to SourceCategoryEvent.NewClicked
            SourceCategoryPage.Naming -> UiR.string.ui_create to SourceCategoryEvent.Named(name)
            is SourceCategoryPage.Editing -> UiR.string.ui_save to SourceCategoryEvent.Saved
            is SourceCategoryPage.Deleting -> UiR.string.ui_delete to SourceCategoryEvent.DeleteConfirmed
        }

    TachiTextButton(onClick = { onEvent(event) }, enabled = isEnabled) {
        Text(text = stringResource(label))
    }
}

// An existing category's members offer its removal in Cancel's place; back still goes back.
@Composable
private fun DismissButton(
    page: SourceCategoryPage,
    onEvent: (SourceCategoryEvent) -> Unit,
) {
    if (page is SourceCategoryPage.Editing && !page.isNew) {
        TachiTextButton(onClick = { onEvent(SourceCategoryEvent.DeleteClicked) }) {
            Text(text = stringResource(UiR.string.ui_delete))
        }
    } else {
        CancelButton(onEvent = onEvent)
    }
}

@Composable
private fun CancelButton(onEvent: (SourceCategoryEvent) -> Unit) {
    TachiTextButton(onClick = { onEvent(SourceCategoryEvent.Dismissed) }) {
        Text(text = stringResource(UiR.string.ui_cancel))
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
