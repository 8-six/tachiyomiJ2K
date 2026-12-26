package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedToggleButton
import eu.kanade.tachiyomi.feature.library.state.NO_FILTER_CHOICE

/**
 * A J2K filter group as connected Expressive toggle buttons. Picking one hides the other until it is
 * picked again, as the J2K tag group does, so an active filter reads as one filled pill.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibraryFilterChoice(
    labels: LibraryFilterLabels,
    choice: Int,
    onChoice: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        val isPicked = choice != NO_FILTER_CHOICE

        listOf(labels.first, labels.second).forEachIndexed { index, label ->
            if (!isPicked || choice == index) {
                val isChecked = choice == index

                FilterToggle(
                    label = label,
                    isChecked = isChecked,
                    onCheckedChange = { checked -> onChoice(if (checked) index else NO_FILTER_CHOICE) },
                    shapes = choiceShapes(index = index, isAlone = isPicked),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun choiceShapes(
    index: Int,
    isAlone: Boolean,
): ToggleButtonShapes =
    when {
        isAlone -> {
            loneFilterShapes()
        }

        index == 0 -> {
            ButtonGroupDefaults.connectedLeadingButtonShapes()
        }

        else -> {
            ButtonGroupDefaults.connectedTrailingButtonShapes()
        }
    }

/** The shape of a filter that stands alone: a pill. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun loneFilterShapes(): ToggleButtonShapes =
    ToggleButtonShapes(
        shape = ButtonGroupDefaults.connectedButtonCheckedShape,
        pressedShape = ToggleButtonDefaults.pressedShape,
        checkedShape = ButtonGroupDefaults.connectedButtonCheckedShape,
    )

// J2K's filter groups are 32 dp high; the touch area stays 48 dp.
private val FilterHeight = 32.dp

/** One filter button. An unset one is an outlined, empty pill, so only a picked one reads as filled. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FilterToggle(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: ToggleButtonShapes,
) {
    TachiOutlinedToggleButton(
        checked = isChecked,
        onCheckedChange = onCheckedChange,
        shapes = shapes,
        modifier = Modifier.heightIn(min = FilterHeight),
        contentPadding = PaddingValues(horizontal = scaled(12.dp), vertical = scaled(4.dp)),
        colors =
            ToggleButtonDefaults.colors(
                containerColor = Color.Transparent,
                checkedContainerColor = MaterialTheme.colorScheme.primary,
                checkedContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
