package eu.kanade.tachiyomi.core.ui.components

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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import eu.kanade.tachiyomi.core.ui.R
import kotlinx.coroutines.launch

const val CATEGORY_SHEET_TAG = "category_sheet"
const val CATEGORY_SHEET_CONFIRM_TAG = "category_sheet_confirm"

private val ConfirmMinHeight = 56.dp
private val DepthIndent = 20.dp

/**
 * The one way to pick the categories of a work, or of several: a checkbox per category and a way to make a new one.
 * [onConfirm] gets the state of every row by name once the sheet is down; [picks] is read when it opens, so the ticks
 * do not move under the finger. A category made here goes to [onCreate] at once and comes back ticked.
 */
@Suppress("UnstableCollections") // Read when the sheet opens.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiCategorySheet(
    picks: List<CategoryPick>,
    onConfirm: (Map<String, ToggleableState>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCreate: (String) -> Unit = {},
) {
    val sheet =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()
    val opening = remember { picks }
    // Out of the sheet, whose window keeps nothing when the activity is recreated.
    val states = rememberSaveable { mutableStateOf(opening.associate { pick -> pick.name to pick.state }) }
    val choices = remember(states) { CategoryChoices(opening = opening, held = states) }

    TachiModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        modifier = modifier.testTag(CATEGORY_SHEET_TAG),
    ) {
        ChoiceList(
            choices = choices,
            onConfirm = { scope.launch { sheet.hide() }.invokeOnCompletion { onConfirm(choices.states) } },
            onCreate = onCreate,
        )
    }
}

/** The rows of an open sheet: the categories it opened with, then the ones made since, each with its state. */
@Stable
private class CategoryChoices(
    private val opening: List<CategoryPick>,
    held: MutableState<Map<String, ToggleableState>>,
) {
    var states by held
        private set

    val rows: List<CategoryPick>
        get() {
            val known = opening.mapTo(mutableSetOf()) { pick -> pick.name }

            return opening + (states.keys - known).map { name -> CategoryPick(name) }
        }

    fun stateOf(pick: CategoryPick): ToggleableState = states[pick.name] ?: pick.state

    fun toggle(pick: CategoryPick) {
        states = states + (pick.name to nextPickState(current = stateOf(pick), initial = pick.state))
    }

    fun add(name: String) {
        states = states + (name to ToggleableState.On)
    }
}

@Composable
private fun ChoiceList(
    choices: CategoryChoices,
    onConfirm: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var isNaming by rememberSaveable { mutableStateOf(false) }
    val rows = choices.rows

    Column(modifier = Modifier.navigationBarsPadding()) {
        TachiSheetHeader(
            title = stringResource(R.string.ui_categories),
            edge = TachiTokens.ListHorizontalMargin,
            actions = { TachiTextButton(onClick = { isNaming = true }) { Text(stringResource(R.string.ui_new)) } },
        )

        if (rows.isEmpty()) {
            Text(
                text = stringResource(R.string.ui_no_categories),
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
                CategoryRow(
                    pick = pick,
                    state = choices.stateOf(pick),
                    onClick = { choices.toggle(pick) },
                    modifier = Modifier.tachiCardRow(isFirst = index == 0, isLast = index == rows.lastIndex),
                )
            }
        }

        ConfirmButton(onClick = onConfirm)
    }

    if (isNaming) {
        CategoryNameDialog(
            taken = rows.map { pick -> pick.name },
            onConfirm = { name ->
                isNaming = false
                choices.add(name)
                onCreate(name)
            },
            onDismiss = { isNaming = false },
        )
    }
}

@Composable
private fun ConfirmButton(onClick: () -> Unit) {
    TachiFilledButton(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = TachiTokens.CardMargin)
                .padding(bottom = LocalTachiSpacing.current.medium)
                .heightIn(min = scaled(ConfirmMinHeight))
                .testTag(CATEGORY_SHEET_CONFIRM_TAG),
    ) { Text(text = stringResource(R.string.ui_save)) }
}

@Composable
private fun CategoryRow(
    pick: CategoryPick,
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
                pick.count?.let { count -> Text(text = count.toString()) }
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

@Preview(widthDp = 360)
@Composable
private fun CategoryChoicesPreview() {
    TachiTheme(dynamicColor = false) {
        ChoiceList(
            choices =
                CategoryChoices(
                    opening =
                        listOf(
                            CategoryPick(name = "Reading", state = ToggleableState.On, count = 62),
                            CategoryPick(name = "Later", state = ToggleableState.Indeterminate, count = 14),
                            CategoryPick(name = "Done", count = 31),
                        ),
                    held = remember { mutableStateOf(emptyMap()) },
                ),
            onConfirm = {},
            onCreate = {},
        )
    }
}
