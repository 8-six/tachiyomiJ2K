package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.CategoryNameDialog
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTriStateCheckbox
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryPick
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.categoryChange
import eu.kanade.tachiyomi.feature.library.state.nextPickState
import kotlinx.coroutines.launch

private val MoveMinHeight = 56.dp

/**
 * The categories of [keys], or of the picked works when it is null. [picks] is read once, so the ticks do not move
 * under the finger.
 */
@Suppress("UnstableCollections") // The works do not change while the sheet is open.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryCategorySheet(
    picks: () -> List<LibraryCategoryPick>,
    onEvent: (LibraryEvent) -> Unit,
    onDismiss: () -> Unit,
    keys: Set<WorkKey>? = null,
) {
    val defaultName = stringResource(R.string.library_category_default)
    val sheet =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()

    TachiModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        LibraryCategoryChoices(
            picks = remember { picks() },
            onConfirm = { states, initial ->
                onEvent(
                    LibraryEvent.SelectionCategoriesSet(
                        change = categoryChange(initial = initial, states = states),
                        movedTo = movedTo(states = states, defaultName = defaultName),
                        keys = keys,
                    ),
                )
                scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
            },
            onCreate = { name -> onEvent(LibraryEvent.CategoryCreated(name)) },
        )
    }
}

/** A checkbox per category, partly checked when only some of the works are in it, and a way to make a new one. */
@Suppress("UnstableCollections") // Read once when the sheet opens.
@Composable
internal fun LibraryCategoryChoices(
    picks: List<LibraryCategoryPick>,
    onConfirm: (Map<String, ToggleableState>, List<LibraryCategoryPick>) -> Unit,
    modifier: Modifier = Modifier,
    onCreate: (String) -> Unit = {},
) {
    // Categories made here: not there when the sheet opened, and ticked at once.
    var created by remember(picks) { mutableStateOf(emptyList<String>()) }
    var isNaming by rememberSaveable { mutableStateOf(false) }
    val rows = picks + created.map { name -> LibraryCategoryPick(name = name, state = ToggleableState.Off) }
    val states =
        remember(picks) {
            mutableStateMapOf<String, ToggleableState>().apply { picks.forEach { pick -> put(pick.name, pick.state) } }
        }

    Column(modifier = modifier.navigationBarsPadding()) {
        TachiSheetHeader(
            title = stringResource(R.string.library_categories),
            edge = TachiTokens.ListHorizontalMargin,
            actions = { TachiTextButton(onClick = { isNaming = true }) { Text(stringResource(R.string.library_new)) } },
        )

        if (rows.isEmpty()) {
            Text(
                text = stringResource(R.string.library_no_categories),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(TachiTokens.ListHorizontalMargin),
            )
        }

        LazyColumn(
            modifier = Modifier.weight(weight = 1f, fill = false),
            contentPadding =
                PaddingValues(
                    top = LocalTachiSpacing.current.small,
                    bottom = LocalTachiSpacing.current.medium,
                ),
        ) {
            itemsIndexed(items = rows, key = { _, pick -> pick.name }) { index, pick ->
                val state = states[pick.name] ?: pick.state

                CategoryRow(
                    pick = pick,
                    state = state,
                    onClick = { states[pick.name] = nextPickState(current = state, initial = pick.state) },
                    modifier = Modifier.tachiCardRow(isFirst = index == 0, isLast = index == rows.lastIndex),
                )
            }
        }

        MoveButton(isEnabled = rows.isNotEmpty(), onClick = { onConfirm(states.toMap(), rows) })
    }

    if (isNaming) {
        CategoryNameDialog(
            taken = rows.map { pick -> pick.name },
            onConfirm = { name ->
                isNaming = false
                created = created + name
                states[name] = ToggleableState.On
                onCreate(name)
            },
            onDismiss = { isNaming = false },
        )
    }
}

@Composable
private fun MoveButton(
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    TachiFilledButton(
        onClick = onClick,
        enabled = isEnabled,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = TachiTokens.CardMargin)
                .padding(bottom = LocalTachiSpacing.current.medium)
                .heightIn(min = scaled(MoveMinHeight)),
    ) { Text(text = stringResource(R.string.library_move)) }
}

private val DepthIndent = 20.dp

@Composable
private fun CategoryRow(
    pick: LibraryCategoryPick,
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        modifier = modifier.triStateToggleable(state = state, role = Role.Checkbox, onClick = onClick),
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.medium),
            ) {
                Text(text = pick.count.toString())
                TachiTriStateCheckbox(state = state)
            }
        },
        colors = tachiItemColors(),
    ) {
        Text(
            text = pick.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = scaled(DepthIndent) * pick.depth),
        )
    }
}

// J2K names the category in the snackbar when the works end in exactly one, or in none.
private fun movedTo(
    states: Map<String, ToggleableState>,
    defaultName: String,
): String? {
    val checked = states.filterValues { state -> state == ToggleableState.On }.keys
    val isPartial = states.containsValue(ToggleableState.Indeterminate)

    return when {
        isPartial -> null
        checked.isEmpty() -> defaultName
        else -> checked.singleOrNull()
    }
}

@Preview(widthDp = 360)
@Composable
private fun LibraryCategoryChoicesPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryCategoryChoices(
            picks =
                listOf(
                    LibraryCategoryPick(name = "Reading", state = ToggleableState.On, count = 62),
                    LibraryCategoryPick(name = "Later", state = ToggleableState.Indeterminate, count = 14),
                    LibraryCategoryPick(name = "Done", state = ToggleableState.Off, count = 31),
                ),
            onConfirm = { _, _ -> },
        )
    }
}
