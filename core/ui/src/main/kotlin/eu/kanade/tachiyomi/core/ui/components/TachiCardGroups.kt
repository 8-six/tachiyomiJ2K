package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp

/** Marks a child of [TachiCardGroups] that sits between two groups instead of on a card. */
const val TACHI_GROUP_BREAK = "tachi_group_break"

private val CardEdge = 16.dp
private val CardGap = 2.dp
private val OuterCorner = 24.dp
private val InnerCorner = 4.dp

/**
 * M3 Expressive grouped rows: every run of rows between two group breaks reads as one card, with large
 * outer corners, small inner ones and a thin gap between rows. Rows draw [tachiCardColor] themselves and
 * this layout only clips them, so a row that hides does not have to tell its neighbours.
 */
@Composable
fun TachiCardGroups(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val edge = CardEdge.roundToPx()
        val width = constraints.maxWidth
        val inner = (width - edge * 2).coerceAtLeast(0)
        val childConstraints = constraints.copy(minWidth = inner, maxWidth = inner, minHeight = 0)
        val children =
            measurables
                .map { measurable ->
                    (measurable.layoutId == TACHI_GROUP_BREAK) to measurable.measure(childConstraints)
                }.filter { (_, placeable) -> placeable.height > 0 }

        val gap = CardGap.roundToPx()

        fun isCard(index: Int) = children.getOrNull(index)?.first == false

        var y = 0
        val positions =
            children.mapIndexed { index, (_, placeable) ->
                if (isCard(index) && isCard(index - 1)) y += gap
                y.also { y += placeable.height }
            }

        // A height below the minimum would be centred, leaving a hole under the title.
        layout(width, constraints.constrainHeight(y + edge)) {
            children.forEachIndexed { index, (isBreak, placeable) ->
                if (isBreak) {
                    placeable.place(edge, positions[index])
                } else {
                    val top = if (isCard(index - 1)) InnerCorner else OuterCorner
                    val bottom = if (isCard(index + 1)) InnerCorner else OuterCorner

                    placeable.placeWithLayer(edge, positions[index]) {
                        shape = RoundedCornerShape(top, top, bottom, bottom)
                        clip = true
                    }
                }
            }
        }
    }
}

/** The space between two groups that have no title. */
@Composable
fun TachiGroupBreak(modifier: Modifier = Modifier) {
    Spacer(modifier = modifier.layoutId(TACHI_GROUP_BREAK).height(CardEdge))
}

@Composable
fun tachiCardColor() = MaterialTheme.colorScheme.surfaceContainerHigh

@Composable
fun tachiItemColors(): ListItemColors = ListItemDefaults.colors(containerColor = tachiCardColor())

/** For rows that are not a list item. */
@Composable
fun Modifier.tachiCard(): Modifier = background(tachiCardColor())
