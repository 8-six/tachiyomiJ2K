package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.R

private val SheetBlockGap = 8.dp
private val ChoiceGap = 8.dp
private val ChoicePadding = 8.dp
private const val ARROW_EXPANDED_DEGREES = 180f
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

/**
 * Settings that belong together on one card, as [TachiCardGroups] draws it, with Material's own rows for the press
 * and the focus.
 */
@Suppress("UnstableCollections") // The tabs build the items once per change.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TachiSettingsGroup(
    items: List<TachiSettingsItem>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = TachiTokens.CardMargin),
        verticalArrangement = Arrangement.spacedBy(CardGap),
    ) {
        items.forEachIndexed { index, item ->
            val shape = tachiCardShape(isFirst = index == 0, isLast = index == items.lastIndex)
            val shapes = ListItemDefaults.shapes(shape = shape, selectedShape = shape)

            when (item) {
                is TachiSettingsItem.Switch -> SwitchItem(item = item, shapes = shapes)
                is TachiSettingsItem.Menu -> MenuItem(item = item, shapes = shapes)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SwitchItem(
    item: TachiSettingsItem.Switch,
    shapes: ListItemShapes,
) {
    ListItem(
        checked = item.isChecked,
        contentPadding = rowPadding(),
        onCheckedChange = item.onCheckedChange,
        enabled = item.isEnabled,
        shapes = shapes,
        colors = rowColors(),
        supportingContent =
            item.subtitle?.let { text ->
                {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.animateContentSize(),
                    )
                }
            },
        trailingContent = { TachiSwitch(checked = item.isChecked, enabled = item.isEnabled) },
        content = { Text(item.label) },
    )
}

// A pick of one option that opens in place, below the row, so it never covers its neighbours.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuItem(
    item: TachiSettingsItem.Menu,
    shapes: ListItemShapes,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val expandedLabel = stringResource(R.string.settings_menu_expanded)
    val collapsedLabel = stringResource(R.string.settings_menu_collapsed)
    val motion = MaterialTheme.motionScheme
    val arrow by animateFloatAsState(
        targetValue = if (isExpanded) ARROW_EXPANDED_DEGREES else 0f,
        animationSpec = motion.fastSpatialSpec(),
        label = "menu arrow",
    )

    Column {
        ListItem(
            onClick = { isExpanded = !isExpanded },
            modifier = Modifier.semantics { stateDescription = if (isExpanded) expandedLabel else collapsedLabel },
            contentPadding = rowPadding(),
            shapes = shapes,
            colors = rowColors(),
            supportingContent = {
                Text(
                    text = item.options.getOrElse(item.selected) { "" },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                )
            },
            trailingContent = {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.rotate(arrow))
            },
            content = { Text(item.label) },
        )

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            val choiceHeight = (LocalTachiSpacing.current.rowHeight - 8.dp).coerceAtLeast(TachiTokens.TouchTarget)

            Column(modifier = Modifier.selectableGroup()) {
                item.options.forEachIndexed { index, option ->
                    val pick = {
                        isExpanded = false
                        item.onSelect(index)
                    }

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = choiceHeight)
                                .selectable(selected = index == item.selected, role = Role.RadioButton, onClick = pick)
                                .padding(horizontal = TachiTokens.ListHorizontalMargin),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(scaled(ChoiceGap)),
                    ) {
                        RadioButton(selected = index == item.selected, onClick = null)
                        Text(text = option, style = MaterialTheme.typography.bodyLarge)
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

/** The title of one group of options in the display sheet. */
@NonRestartableComposable
@Composable
fun TachiSettingsSection(
    title: String,
    modifier: Modifier = Modifier,
) {
    TachiSectionTitle(title = title, modifier = modifier)
}

// The row padding follows the app density, so the sheets pack tighter in Comfortable and Compact.
@Composable
@ReadOnlyComposable
private fun rowPadding(): PaddingValues =
    PaddingValues(horizontal = TachiTokens.ListHorizontalMargin, vertical = LocalTachiSpacing.current.itemVertical)

// A switch row keeps the same container whether it is on or off, as in J2K: the state reads from the switch.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rowColors(): ListItemColors =
    ListItemDefaults.segmentedColors(
        containerColor = tachiCardColor(),
        disabledContainerColor = tachiCardColor(),
        selectedContainerColor = tachiCardColor(),
    )
