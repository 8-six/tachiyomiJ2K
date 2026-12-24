package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.NewCategoryButton
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTriStateCheckbox
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryPick
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryPicks
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.categoryChange
import eu.kanade.tachiyomi.feature.library.state.nextPickState

private val ListMaxHeight = 360.dp
private val RowSpacing = 8.dp
private val DepthIndent = 20.dp

/** The selection bar's "Move to categories" button; [picks] is read when the dialog opens. */
@Composable
internal fun LibraryMoveToCategoriesAction(
    picks: () -> LibraryCategoryPicks,
    onEvent: (LibraryEvent) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    TachiTooltip(label = stringResource(R.string.library_move_to_categories)) {
        TachiIconButton(onClick = { isOpen = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_label_24dp),
                contentDescription = stringResource(R.string.library_move_to_categories),
            )
        }
    }

    if (isOpen) {
        val defaultName = stringResource(R.string.library_category_default)

        LibraryCategoryPickerDialog(
            picks = remember { picks() },
            onConfirm = { states, initial ->
                isOpen = false
                onEvent(
                    LibraryEvent.SelectionCategoriesSet(
                        change = categoryChange(initial = initial, states = states),
                        movedTo = movedTo(states = states, defaultName = defaultName),
                    ),
                )
            },
            onDismiss = { isOpen = false },
            onCreate = { key -> onEvent(LibraryEvent.CategoryCreated(key)) },
        )
    }
}

/**
 * J2K's "Move to categories": a checkbox per category of the picked works' kinds, partly checked
 * when only some of them are in it, and "New category". Kinds get a heading only when the picks mix them.
 */
@Composable
internal fun LibraryCategoryPickerDialog(
    picks: LibraryCategoryPicks,
    onConfirm: (Map<CategoryKey, ToggleableState>, LibraryCategoryPicks) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCreate: (CategoryKey) -> Unit = {},
) {
    // Categories made here: not there when the dialog opened, and ticked at once, as J2K does.
    var created by remember(picks) { mutableStateOf(emptyList<CategoryKey>()) }
    val rows = picks.items + created.map { key -> LibraryCategoryPick(key = key, state = ToggleableState.Off) }
    val kinds = picks.kinds.ifEmpty { picks.items.map { pick -> pick.key.kind }.distinct() }
    val states =
        remember(picks) {
            mutableStateMapOf<CategoryKey, ToggleableState>().apply {
                picks.items.forEach { pick -> put(pick.key, pick.state) }
            }
        }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.library_move_to_categories)) },
        text = {
            CategoryPickList(
                rows = rows,
                kinds = kinds,
                states = states,
                onCreate = { key ->
                    created = created + key
                    states[key] = ToggleableState.On
                    onCreate(key)
                },
            )
        },
        confirmButton = {
            TachiTextButton(
                onClick = { onConfirm(states.toMap(), picks.copy(items = rows)) },
                enabled = rows.isNotEmpty(),
            ) {
                Text(text = stringResource(R.string.library_move))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}

@Suppress("UnstableCollections") // Built for each dialog recomposition.
@Composable
private fun CategoryPickList(
    rows: List<LibraryCategoryPick>,
    kinds: List<MediaKind>,
    states: SnapshotStateMap<CategoryKey, ToggleableState>,
    onCreate: (CategoryKey) -> Unit,
) {
    LazyColumn(modifier = Modifier.heightIn(max = ListMaxHeight)) {
        if (rows.isEmpty()) {
            item { Text(text = stringResource(R.string.library_no_categories)) }
        }

        kinds.forEach { kind ->
            val kindRows = rows.filter { pick -> pick.key.kind == kind }

            if (kinds.size > 1) item(key = kind) { KindHeading(kind) }
            items(items = kindRows, key = { pick -> pick.key.toString() }) { pick ->
                CategoryPickRow(
                    name = pick.key.name,
                    state = states[pick.key] ?: pick.state,
                    modifier = Modifier.padding(start = DepthIndent * pick.depth),
                    onClick = {
                        states[pick.key] =
                            nextPickState(current = states[pick.key] ?: pick.state, initial = pick.state)
                    },
                )
            }

            item(key = "new-$kind") {
                NewCategoryButton(
                    taken = kindRows.map { pick -> pick.key.name },
                    onCreate = { name -> onCreate(CategoryKey(kind = kind, name = name)) },
                )
            }
        }
    }
}

@Composable
private fun KindHeading(kind: MediaKind) {
    val label = if (kind == MediaKind.MANGA) R.string.library_kind_manga else R.string.library_title_novels

    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier
                .padding(vertical = RowSpacing)
                .semantics { heading() },
    )
}

@Composable
private fun CategoryPickRow(
    name: String,
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .triStateToggleable(state = state, role = Role.Checkbox, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TachiTriStateCheckbox(state = state)
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = RowSpacing),
        )
    }
}

// J2K names the category in the snackbar when the works end in exactly one, or in none.
private fun movedTo(
    states: Map<CategoryKey, ToggleableState>,
    defaultName: String,
): String? {
    val checked = states.filterValues { state -> state == ToggleableState.On }.keys
    val isPartial = states.containsValue(ToggleableState.Indeterminate)

    return when {
        isPartial -> null
        checked.isEmpty() -> defaultName
        else -> checked.singleOrNull()?.name
    }
}

@Preview(widthDp = 360)
@Composable
private fun CategoryPickerDialogPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryCategoryPickerDialog(
            picks =
                LibraryCategoryPicks(
                    listOf(
                        LibraryCategoryPick(CategoryKey(MediaKind.MANGA, "Reading"), ToggleableState.On),
                        LibraryCategoryPick(CategoryKey(MediaKind.MANGA, "Later"), ToggleableState.Indeterminate),
                        LibraryCategoryPick(CategoryKey(MediaKind.MANGA, "Done"), ToggleableState.Off),
                    ),
                ),
            onConfirm = { _, _ -> },
            onDismiss = {},
        )
    }
}
