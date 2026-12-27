// The title moves over a bar with a fixed height.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import kotlin.math.roundToInt

const val TACHI_SMALL_TITLE_TAG = "tachi_small_title"

// J2K's expanded app bar: the big title starts under the 56 dp toolbar and a 52 dp margin, and keeps 12 dp below. A
// short window gets a smaller title only 12 dp under the toolbar.
private val TitleTopPadding = 108.dp
private val ShortTitleTopPadding = 68.dp
private val TitleBottomPadding = 12.dp
private val ShortWindow = 600.dp
private val SmallTitleSize = 20.sp

private const val BIG_TITLE_ID = "big"
private const val SMALL_TITLE_ID = "small"

// J2K's fade: the big title is gone at about 72% of its fold and the small title is full at its end.
private const val FADE_OFFSET = 1.45f
private const val FADE_SPEED = 2f
private const val SMALL_FADE_START = 0.05f

/**
 * The big J2K tab title that scrolls away with the content under it, as the library, recents and
 * browse tabs show it above their floating search card, under the space of J2K's toolbar row.
 *
 * With a [toolbarRowHeight], as on J2K's library, the top of that space is the toolbar row: while the
 * big title folds and fades, a small centered title fades in there and stays pinned, then the row
 * leaves last and the search card floats alone. [actions] stand at the end of the big title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiCollapsingTitle(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    toolbarRowHeight: Dp = 0.dp,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val state = scrollBehavior.state
    val rowPx = with(LocalDensity.current) { toolbarRowHeight.roundToPx() }
    val bigHeight = remember { mutableIntStateOf(0) }

    // Composed only while it can be seen, so the tree holds one title at rest and when fully folded.
    val isSmallTitleShown by remember(state, rowPx) {
        derivedStateOf {
            val height = bigHeight.intValue
            val scrolled = -state.heightOffset

            rowPx > 0 && height > rowPx && scrolled < height && smallAlpha(scrolled, height - rowPx) > 0f
        }
    }

    Layout(
        content = {
            BigTitle(title = title, actions = actions, modifier = Modifier.layoutId(BIG_TITLE_ID))

            if (isSmallTitleShown) {
                SmallTitle(title = title, modifier = Modifier.layoutId(SMALL_TITLE_ID).height(toolbarRowHeight))
            }
        },
        modifier = modifier.clipToBounds(),
    ) { measurables, constraints ->
        val big =
            measurables
                .first { measurable -> measurable.layoutId == BIG_TITLE_ID }
                .measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val small =
            measurables
                .firstOrNull { measurable -> measurable.layoutId == SMALL_TITLE_ID }
                ?.measure(constraints.copy(minHeight = 0))
        val limit = -big.height.toFloat()

        if (state.heightOffsetLimit != limit) state.heightOffsetLimit = limit
        if (bigHeight.intValue != big.height) bigHeight.intValue = big.height

        // Reading the offset here keeps scrolling to a relayout, with no recomposition.
        val height =
            (big.height + state.heightOffset)
                .roundToInt()
                .coerceIn(minimumValue = 0, maximumValue = big.height)
        val fold = big.height - rowPx

        layout(constraints.maxWidth, height) {
            if (rowPx > 0 && fold > 0) {
                big.placeWithLayer(x = 0, y = height - big.height) {
                    alpha = fadeValue(-state.heightOffset, fold).coerceIn(minimumValue = 0f, maximumValue = 1f)
                }
            } else {
                big.place(x = 0, y = height - big.height)
            }

            // The row stays at the top until the fold is done, then leaves with the rest.
            small?.placeWithLayer(x = 0, y = (height - rowPx).coerceAtMost(0)) {
                alpha = smallAlpha(-state.heightOffset, fold) * visibleFraction(height, rowPx)
            }
        }
    }
}

@Composable
private fun BigTitle(
    title: String,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    // An unmeasured window (no height) keeps the tall title.
    val isShort = windowHeight > 0 && with(LocalDensity.current) { windowHeight.toDp() } < ShortWindow

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier.padding(
                start = TachiTokens.ListHorizontalMargin,
                end = scaled(12.dp),
                top = if (isShort) ShortTitleTopPadding else TitleTopPadding,
                bottom = TitleBottomPadding,
            ),
    ) {
        Text(
            text = title,
            style = if (isShort) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

// J2K's centered toolbar title.
@Composable
private fun SmallTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = title,
            // J2K's toolbar title.
            style = MaterialTheme.typography.titleLarge.copy(fontSize = SmallTitleSize),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin).testTag(TACHI_SMALL_TITLE_TAG),
        )
    }
}

private fun smallAlpha(
    scrolled: Float,
    fold: Int,
): Float = ((SMALL_FADE_START - fadeValue(scrolled, fold)) * FADE_SPEED).coerceIn(minimumValue = 0f, maximumValue = 1f)

private fun fadeValue(
    scrolled: Float,
    fold: Int,
): Float = FADE_OFFSET - FADE_SPEED * scrolled / fold

// The share of the toolbar row still on screen, so the row fades as it leaves.
private fun visibleFraction(
    height: Int,
    rowPx: Int,
): Float = (height.toFloat() / rowPx).coerceIn(minimumValue = 0f, maximumValue = 1f)
