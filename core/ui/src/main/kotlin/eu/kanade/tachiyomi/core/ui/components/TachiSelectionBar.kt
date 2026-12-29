package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val BarHeight = 56.dp
private val CountPadding = 4.dp

/**
 * The bar of a selection inside a page or a sheet: close, what is picked, then the [actions]. [count] rolls up or down
 * as it changes; [label] names it, or says what to pick next. [color] is clear in a bar that is part of a larger
 * surface.
 */
@Suppress("LongParameterList") // The close button, the counted label and the actions slot.
@Composable
fun TachiSelectionBar(
    count: Int,
    label: @Composable (count: Int) -> String,
    closeDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(
        modifier = modifier.heightIn(min = BarHeight),
        shape = MaterialTheme.shapes.extraLarge,
        color = color,
        contentColor = contentColorFor(color),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TachiIconButton(icon = Icons.Default.Close, contentDescription = closeDescription, onClick = onClose)

            ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                TachiSelectionCount(
                    count = count,
                    label = label,
                    modifier = Modifier.weight(1f).padding(horizontal = scaled(CountPadding)),
                )
            }

            actions()
        }
    }
}
