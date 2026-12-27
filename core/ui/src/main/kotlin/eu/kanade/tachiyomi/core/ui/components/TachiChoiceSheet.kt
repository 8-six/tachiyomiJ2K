package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import kotlinx.coroutines.launch

private val RowEdge = 24.dp
private val RowVertical = 4.dp
private val RadioGap = 16.dp

/**
 * The pick of one of many [options] over a screen: a tap picks, and [onSelect] closes it once the sheet is gone. It
 * starts at the [selected] one. Inside another sheet or a dialog the choice opens [TachiChoiceDialog].
 */
@Suppress("UnstableCollections", "LongParameterList") // Its labels are built once per change of the row that opens it.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiChoiceSheet(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceAtLeast(0))
    val sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()
    var isPicked by remember { mutableStateOf(false) }

    TachiModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier, sheetState = sheet) {
        TachiSheetHeader(title = title)
        LazyColumn(state = list, modifier = Modifier.selectableGroup()) {
            itemsIndexed(options) { index, option ->
                ChoiceSheetRow(
                    label = option,
                    isSelected = index == selected,
                    onClick = {
                        // A second tap while the sheet leaves picks nothing.
                        if (!isPicked) {
                            isPicked = true
                            scope.launch { sheet.hide() }.invokeOnCompletion { onSelect(index) }
                        }
                    },
                    modifier = Modifier.testTag(TACHI_CHOICE_TAG + index),
                )
            }
        }
    }
}

@Composable
private fun ChoiceSheetRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = spacing.rowHeight)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = spacing.scaled(RowEdge), vertical = spacing.scaled(RowVertical)),
        horizontalArrangement = Arrangement.spacedBy(spacing.scaled(RadioGap)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        TachiRadioButton(selected = isSelected)
    }
}
