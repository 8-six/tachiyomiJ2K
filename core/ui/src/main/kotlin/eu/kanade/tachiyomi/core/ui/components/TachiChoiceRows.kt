package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val LabelGap = 16.dp
private val RowVertical = 4.dp

/** A row with a checkbox before its [content]; the whole row turns it. */
@Suppress("LongParameterList") // The state, its change, the row's room and the label slot.
@Composable
fun TachiCheckRow(
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    edge: Dp = 0.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val toggle =
        Modifier.toggleable(
            value = isChecked,
            enabled = isEnabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        )

    ChoiceRowLayout(edge = edge, modifier = modifier, clickModifier = toggle) {
        TachiCheckbox(checked = isChecked, enabled = isEnabled)
        content()
    }
}

/** A row with a radio button before its [content]; the whole row picks it. */
@Suppress("LongParameterList") // The state, its change, the row's room and the label slot.
@Composable
fun TachiRadioRow(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    edge: Dp = 0.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val select =
        Modifier.selectable(selected = isSelected, enabled = isEnabled, role = Role.RadioButton, onClick = onClick)

    ChoiceRowLayout(edge = edge, modifier = modifier, clickModifier = select) {
        TachiRadioButton(selected = isSelected, enabled = isEnabled)
        content()
    }
}

/** A row with a switch after its [content], which takes the width left; the whole row turns it. */
@Suppress("LongParameterList") // The state, its change, the row's room and the label slot.
@Composable
fun TachiSwitchRow(
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    edge: Dp = 0.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val toggle =
        Modifier.toggleable(value = isChecked, enabled = isEnabled, role = Role.Switch, onValueChange = onCheckedChange)

    ChoiceRowLayout(edge = edge, modifier = modifier, clickModifier = toggle) {
        content()
        TachiSwitch(checked = isChecked, enabled = isEnabled)
    }
}

/** A row whose box goes through three states before its [content]; [onClick] picks the next one. */
@Suppress("LongParameterList") // The state, its change, the row's room and the label slot.
@Composable
fun TachiTriStateRow(
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    edge: Dp = 0.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val toggle = Modifier.triStateToggleable(state = state, role = Role.Checkbox, onClick = onClick)

    ChoiceRowLayout(edge = edge, modifier = modifier, clickModifier = toggle) {
        TachiTriStateCheckbox(state = state)
        content()
    }
}

// Every one of these rows has the same height, gap and text, so a list of them looks alike on every screen.
@Composable
private fun ChoiceRowLayout(
    edge: Dp,
    modifier: Modifier = Modifier,
    clickModifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = spacing.rowHeight)
                .then(clickModifier)
                .tachiIndent()
                .padding(horizontal = edge, vertical = spacing.scaled(RowVertical)),
        horizontalArrangement = Arrangement.spacedBy(spacing.scaled(LabelGap)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProvideTextStyle(MaterialTheme.typography.bodyLarge) { content() }
    }
}
