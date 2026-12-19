package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedToggleButton
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

                OutlinedToggleButton(
                    checked = isChecked,
                    onCheckedChange = { checked -> onChoice(if (checked) index else NO_FILTER_CHOICE) },
                    shapes = choiceShapes(index = index, isAlone = isPicked),
                    // An unset filter is an outlined, empty pill, so only a picked one reads as filled.
                    colors =
                        ToggleButtonDefaults.colors(
                            containerColor = Color.Transparent,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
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
            ToggleButtonShapes(
                shape = ButtonGroupDefaults.connectedButtonCheckedShape,
                pressedShape = ToggleButtonDefaults.pressedShape,
                checkedShape = ButtonGroupDefaults.connectedButtonCheckedShape,
            )
        }

        index == 0 -> {
            ButtonGroupDefaults.connectedLeadingButtonShapes()
        }

        else -> {
            ButtonGroupDefaults.connectedTrailingButtonShapes()
        }
    }
