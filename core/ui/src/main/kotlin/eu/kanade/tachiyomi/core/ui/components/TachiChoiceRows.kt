package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/** A row with a checkbox before its [content]; the whole row turns it. */
@Suppress("LongParameterList") // The state, its change, the row's look and the label slot.
@Composable
fun TachiCheckRow(
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    style: TachiRowStyle = TachiRowStyle(),
    content: @Composable RowScope.() -> Unit,
) {
    val toggle =
        Modifier.toggleable(
            value = isChecked,
            enabled = isEnabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        )

    ChoiceRowLayout(style = style, modifier = modifier.choiceRow(style = style, click = toggle)) {
        Checkbox(checked = isChecked, onCheckedChange = null, enabled = isEnabled)
        content()
    }
}

/** A row with a radio button before its [content]; the whole row picks it. */
@Suppress("LongParameterList") // The state, its change, the row's look and the label slot.
@Composable
fun TachiRadioRow(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    style: TachiRowStyle = TachiRowStyle(),
    content: @Composable RowScope.() -> Unit,
) {
    val select =
        Modifier.selectable(selected = isSelected, enabled = isEnabled, role = Role.RadioButton, onClick = onClick)

    ChoiceRowLayout(style = style, modifier = modifier.choiceRow(style = style, click = select)) {
        RadioButton(selected = isSelected, onClick = null, enabled = isEnabled)
        content()
    }
}

/** A row with a switch after its [content], which takes the width left; the whole row turns it. */
@Suppress("LongParameterList") // The state, its change, the row's look and the label slot.
@Composable
fun TachiSwitchRow(
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    style: TachiRowStyle = TachiRowStyle(),
    content: @Composable RowScope.() -> Unit,
) {
    val toggle =
        Modifier.toggleable(value = isChecked, enabled = isEnabled, role = Role.Switch, onValueChange = onCheckedChange)

    ChoiceRowLayout(style = style, modifier = modifier.choiceRow(style = style, click = toggle)) {
        content()
        TachiSwitch(checked = isChecked, enabled = isEnabled)
    }
}

private fun Modifier.choiceRow(
    style: TachiRowStyle,
    click: Modifier,
): Modifier =
    fillMaxWidth()
        .heightIn(min = style.minHeight)
        .then(click)
        .padding(PaddingValues(horizontal = style.edge, vertical = style.vertical))

@Composable
private fun ChoiceRowLayout(
    style: TachiRowStyle,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(style.gap),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
