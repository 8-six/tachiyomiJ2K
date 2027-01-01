package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFoldExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiUnfoldEnter

private val SheetBlockGap = 8.dp
private val ChoiceGap = 8.dp
private val ChoicePadding = 8.dp
private const val DISABLED_ALPHA = 0.38f
private const val STACK_FONT_SCALE = 1.3f

/** One row of a settings group: a switch or a menu of options. */
@Immutable
sealed interface TachiSettingsItem {
    /** A switch; [subtitle] explains the option, or why it is off when [isEnabled] is false. */
    data class Switch(
        val label: String,
        val isChecked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        val subtitle: String? = null,
        val isEnabled: Boolean = true,
    ) : TachiSettingsItem

    /** A pick of one option from a menu, with the picked option shown under the label. */
    data class Menu(
        val label: String,
        val options: List<String>,
        val selected: Int,
        val onSelect: (Int) -> Unit,
    ) : TachiSettingsItem
}

/** Settings that belong together on one card, as [TachiCardGroups] draws it. */
@Suppress("UnstableCollections") // The tabs build the items once per change.
@Composable
fun TachiSettingsGroup(
    items: List<TachiSettingsItem>,
    modifier: Modifier = Modifier,
) {
    TachiCardGroups(modifier = modifier.padding(horizontal = TachiTokens.CardMargin), margin = 0.dp) {
        for (item in items) {
            when (item) {
                is TachiSettingsItem.Switch -> SwitchItem(item = item)
                is TachiSettingsItem.Menu -> MenuItem(item = item)
            }
        }
    }
}

@Composable
private fun SwitchItem(item: TachiSettingsItem.Switch) {
    TachiSettingRow(
        modifier =
            Modifier
                .alpha(if (item.isEnabled) 1f else DISABLED_ALPHA)
                .toggleable(
                    value = item.isChecked,
                    enabled = item.isEnabled,
                    role = Role.Switch,
                    onValueChange = item.onCheckedChange,
                ),
        supportingContent = item.subtitle?.let { text -> { Text(text = text) } },
        // The row already fades as a whole, so the switch does not fade a second time.
        trailingContent = { TachiSwitch(checked = item.isChecked) },
    ) {
        Text(text = item.label)
    }
}

// A pick of one option that opens in place, below the row, so it never covers its neighbours.
@Composable
private fun MenuItem(item: TachiSettingsItem.Menu) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Column {
        TachiSettingRow(
            modifier =
                Modifier
                    .tachiFold(isExpanded = isExpanded, onExpandedChange = { isOpen -> isExpanded = isOpen }),
            supportingContent = {
                Text(
                    text = item.options.getOrElse(item.selected) { "" },
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = { TachiFoldArrow(isExpanded = isExpanded) },
        ) {
            Text(text = item.label)
        }

        AnimatedVisibility(visible = isExpanded, enter = tachiUnfoldEnter(), exit = tachiFoldExit()) {
            Column(modifier = Modifier.tachiCard().selectableGroup()) {
                item.options.forEachIndexed { index, option ->
                    TachiRadioRow(
                        isSelected = index == item.selected,
                        onClick = {
                            isExpanded = false
                            item.onSelect(index)
                        },
                        edge = TachiTokens.ListHorizontalMargin,
                    ) {
                        Text(text = option)
                    }
                }
            }
        }
    }
}

/**
 * A pick of one option as Expressive toggle buttons that share the width and the height, the picked
 * one filled. Labels stay on one line, so at a large font scale the buttons stack in a column
 * instead of squeezing.
 */
@Suppress("UnstableCollections", "LongParameterList") // Labels built once per change; the choice, title and margin.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TachiChoiceButtons(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    margin: Dp = TachiTokens.ListHorizontalMargin,
) {
    val isStacked = LocalDensity.current.fontScale >= STACK_FONT_SCALE

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .tachiIndent()
                .padding(horizontal = margin, vertical = scaled(SheetBlockGap)),
        verticalArrangement = Arrangement.spacedBy(scaled(ChoiceGap)),
    ) {
        title?.let { text ->
            TachiHeadingText(text = text)
        }

        if (isStacked) {
            Column(verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                options.indices.forEach { index ->
                    ChoiceButton(
                        options = options,
                        index = index,
                        selected = selected,
                        onSelect = onSelect,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            ChoiceButtonRow(options = options, selected = selected, onSelect = onSelect)
        }
    }
}

@Suppress("UnstableCollections") // The labels are built once per change by the tab that owns the choice.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChoiceButtonRow(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    BoxWithConstraints {
        val gaps = ButtonGroupDefaults.ConnectedSpaceBetween * (options.size - 1)
        // A label breaks between its words, never inside one.
        val labelSize =
            fittingTextSize(
                texts = options.flatMap { option -> option.split(' ') },
                room = (maxWidth - gaps) / options.size - scaled(ChoicePadding) * 2,
                style = MaterialTheme.typography.labelLarge,
            )

        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            options.indices.forEach { index ->
                ChoiceButton(
                    options = options,
                    index = index,
                    selected = selected,
                    onSelect = onSelect,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    labelSize = labelSize,
                )
            }
        }
    }
}

@Suppress("UnstableCollections", "LongParameterList") // One button of the group, with the size its labels share.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChoiceButton(
    options: List<String>,
    index: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labelSize: TextUnit = TextUnit.Unspecified,
) {
    ToggleButton(
        checked = index == selected,
        onCheckedChange = { onSelect(index) },
        modifier = modifier,
        // Narrow side padding and a second line, so a phone does not cut a label such as "More rounded".
        contentPadding = PaddingValues(horizontal = scaled(ChoicePadding), vertical = scaled(ChoicePadding)),
        shapes =
            when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            },
    ) {
        Text(
            text = options[index],
            fontSize = labelSize,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
