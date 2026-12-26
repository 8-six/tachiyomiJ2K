package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.designsystem.theme.tachiCountRoll

private val BarHeight = 56.dp
private val BarShape = RoundedCornerShape(28.dp)
private val CountPadding = 4.dp

/**
 * The bar of every selection mode: close, what is picked, then the [actions]. [count] rolls up or down as it changes;
 * [label] names it, or says what to pick next. [color] is clear in a bar that is part of a larger surface.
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
        shape = BarShape,
        color = color,
        contentColor = contentColorFor(color),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TachiIconButton(icon = Icons.Default.Close, contentDescription = closeDescription, onClick = onClose)

            val isReduced = LocalReduceMotion.current

            AnimatedContent(
                targetState = count,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = scaled(CountPadding))
                        .semantics { liveRegion = LiveRegionMode.Polite },
                transitionSpec = { tachiCountRoll(isUp = targetState > initialState, isReduced = isReduced) },
                label = "selected count",
            ) { picked ->
                Text(
                    text = label(picked),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            actions()
        }
    }
}
