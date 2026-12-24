package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState

// The marks of a choice whose row, list item or menu entry takes the click; [TachiCheckRow] and [TachiRadioRow] are
// the whole row where its layout fits.

/** A checkbox that shows its row's state. */
@NonRestartableComposable
@Composable
fun TachiCheckbox(
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Checkbox(checked = checked, onCheckedChange = null, modifier = modifier, enabled = enabled)
}

/** A checkbox of three states that shows its row's. */
@NonRestartableComposable
@Composable
fun TachiTriStateCheckbox(
    state: ToggleableState,
    modifier: Modifier = Modifier,
) {
    TriStateCheckbox(state = state, onClick = null, modifier = modifier)
}

/** A radio button that shows whether its row is the one picked. */
@NonRestartableComposable
@Composable
fun TachiRadioButton(
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    RadioButton(selected = selected, onClick = null, modifier = modifier, enabled = enabled)
}
