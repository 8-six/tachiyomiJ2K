package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

/** Marks a child of [TachiCardGroups] that sits between two groups instead of on a card. */
const val TACHI_GROUP_BREAK = "tachi_group_break"

/** Marks the title of a group, which stands clear of the card before it. */
internal const val TACHI_GROUP_TITLE = "tachi_group_title"

private val CardGap = 2.dp
private val TitleTop = 20.dp

// J2K's container corners, scaled by the theme's corner style.
private val OuterCorner = 12.dp
private val InnerCorner = 3.dp

/**
 * M3 Expressive grouped rows: every run of rows between two group breaks reads as one card, with
 * larger outer corners, small inner ones and a thin gap between rows. Rows draw [tachiCardColor] themselves and
 * this layout only clips them, so a row that hides does not have to tell its neighbours. [margin] is the
 * space at the sides and below; a group placed beside something else has none.
 */
@Composable
fun TachiCardGroups(
    modifier: Modifier = Modifier,
    margin: Dp = TachiTokens.CardMargin,
    content: @Composable () -> Unit,
) {
    val titleTop = scaled(TitleTop)
    val corners = LocalTachiAppearance.current.corners

    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val edge = margin.roundToPx()
        val width = constraints.maxWidth
        val inner = (width - edge * 2).coerceAtLeast(0)
        val childConstraints = constraints.copy(minWidth = inner, maxWidth = inner, minHeight = 0)
        val measured =
            measurables.map { measurable ->
                CardChild(
                    isCard = measurable.layoutId != TACHI_GROUP_BREAK && measurable.layoutId != TACHI_GROUP_TITLE,
                    isTitle = measurable.layoutId == TACHI_GROUP_TITLE,
                    placeable = measurable.measure(childConstraints),
                )
            }

        val children = measured.filter { child -> child.placeable.height > 0 }
        val positions = stackPositions(children = children, gap = CardGap.roundToPx(), titleTop = titleTop.roundToPx())
        val bottom = children.lastOrNull()?.let { last -> positions.last() + last.placeable.height } ?: 0

        // A height below the minimum would be centred, leaving a hole under the title.
        layout(width = width, height = constraints.constrainHeight(bottom + edge)) {
            children.forEachIndexed { index, child ->
                if (child.isCard) {
                    val isFirst = children.getOrNull(index - 1)?.isCard != true
                    val isLast = children.getOrNull(index + 1)?.isCard != true

                    placeCard(
                        placeable = child.placeable,
                        x = edge,
                        y = positions[index],
                        shape = cardShape(isFirst = isFirst, isLast = isLast, corners = corners),
                    )
                } else {
                    child.placeable.place(x = edge, y = positions[index])
                }
            }
        }
    }
}

private data class CardChild(
    val isCard: Boolean,
    val isTitle: Boolean,
    val placeable: Placeable,
)

private fun stackPositions(
    children: List<CardChild>,
    gap: Int,
    titleTop: Int,
): List<Int> {
    var y = 0

    return children.mapIndexed { index, child ->
        if (child.isCard && children.getOrNull(index - 1)?.isCard == true) y += gap

        if (child.isTitle && index > 0) y += titleTop

        y.also { y += child.placeable.height }
    }
}

private fun Placeable.PlacementScope.placeCard(
    placeable: Placeable,
    x: Int,
    y: Int,
    shape: RoundedCornerShape,
) {
    placeable.placeWithLayer(x = x, y = y) {
        this.shape = shape
        clip = true
    }
}

/** The shape of a group row: the outer corners at its ends and the tighter inner ones between rows. */
internal fun cardShape(
    isFirst: Boolean,
    isLast: Boolean,
    corners: ThemeCorners,
): RoundedCornerShape {
    val top = (if (isFirst) OuterCorner else InnerCorner) * corners.scale
    val bottom = (if (isLast) OuterCorner else InnerCorner) * corners.scale

    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/**
 * One row of a card group in a lazy list, shaped as [TachiCardGroups] shapes its cards: the group's margins, the
 * line between its rows and the larger corners at its two ends.
 */
@Composable
@ReadOnlyComposable
fun Modifier.tachiCardRow(
    isFirst: Boolean,
    isLast: Boolean,
): Modifier {
    val side = TachiTokens.CardMargin

    return padding(start = side, end = side, top = if (isFirst) 0.dp else CardGap)
        .clip(tachiCardShape(isFirst = isFirst, isLast = isLast))
        .background(tachiCardColor())
}

/** The shape of [tachiCardRow], for a row that places itself. */
@Composable
@ReadOnlyComposable
fun tachiCardShape(
    isFirst: Boolean,
    isLast: Boolean,
): Shape = cardShape(isFirst = isFirst, isLast = isLast, corners = LocalTachiAppearance.current.corners)

/** The space between two groups that have no title. */
@Composable
fun TachiGroupBreak(modifier: Modifier = Modifier) {
    Spacer(modifier = modifier.layoutId(TACHI_GROUP_BREAK).height(TachiTokens.ListHorizontalMargin))
}

@Composable
@ReadOnlyComposable
fun tachiCardColor() = MaterialTheme.colorScheme.surfaceContainerHigh

@Composable
fun tachiItemColors(): ListItemColors = ListItemDefaults.colors(containerColor = tachiCardColor())

/** For rows that are not a list item. */
@Composable
@ReadOnlyComposable
fun Modifier.tachiCard(): Modifier = background(tachiCardColor())
