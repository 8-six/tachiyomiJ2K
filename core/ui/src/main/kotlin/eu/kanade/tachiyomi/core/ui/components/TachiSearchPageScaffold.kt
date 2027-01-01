// The title moves over a bar with a fixed height.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import kotlin.math.roundToInt

// The big title stands where the tabs' titles do: 52 dp under the toolbar, or 12 dp in a short window.
private val TitleGap = 52.dp
private val ShortTitleGap = 12.dp
private val TitleBottom = 12.dp
private val ShortWindow = 600.dp
private val BarEdge = 4.dp
private val SmallTitleStart = 52.dp

// The big title is gone when the toolbar's one starts to show, so they never cross.
private const val HALF_FOLD = 0.5f

private enum class HeaderPart { NAVIGATION, SMALL_TITLE, BIG_TITLE, ACTIONS }

/**
 * A page with a way back that looks like the main tabs: the big title with its [actions] beside it, over the floating
 * search [card]. As the page scrolls the title folds into the toolbar row and the actions ride up with it, so the way
 * back and the actions are always at hand. The card gets the modifier that places it.
 */
@Suppress("LongParameterList") // The slots of the scaffold and its header.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiSearchPageScaffold(
    title: String,
    navigationIcon: @Composable () -> Unit,
    card: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val collapse = remember(scrollBehavior) { CollapseWhenScrollable(scrollBehavior.nestedScrollConnection) }

    TachiScaffold(
        modifier = modifier.nestedScroll(collapse),
        topBar = {
            Column(modifier = Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)) {
                FoldingHeader(
                    title = title,
                    state = scrollBehavior.state,
                    navigationIcon = navigationIcon,
                    actions = actions,
                )
                card(Modifier.tachiSearchCardPlace())
            }
        },
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoldingHeader(
    title: String,
    state: TopAppBarState,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val isShort = windowHeight > 0 && with(LocalDensity.current) { windowHeight.toDp() } < ShortWindow
    // Composed only once the fold is under way, so the page holds one title at rest.
    val isSmallTitleShown by remember(state) { derivedStateOf { state.collapsedFraction > HALF_FOLD } }

    val margin = TachiTokens.ListHorizontalMargin

    Layout(
        content = {
            Row(modifier = Modifier.layoutId(HeaderPart.NAVIGATION)) { ToolbarNavigation(icon = navigationIcon) }

            if (isSmallTitleShown) {
                Text(
                    text = title,
                    style = toolbarTitleStyle(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.layoutId(HeaderPart.SMALL_TITLE),
                )
            }

            Text(
                text = title,
                style =
                    if (isShort) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.layoutId(HeaderPart.BIG_TITLE).semantics { heading() },
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.layoutId(HeaderPart.ACTIONS),
                content = actions,
            )
        },
    ) { measurables, constraints ->
        foldingHeader(
            parts = measurables.associateBy { measurable -> checkNotNull(measurable.layoutId) as HeaderPart },
            constraints = constraints,
            state = state,
            gap = if (isShort) ShortTitleGap else TitleGap,
            margin = margin,
        )
    }
}

// Reading the offset while measuring keeps scrolling free of recomposition.
@OptIn(ExperimentalMaterial3Api::class)
private fun MeasureScope.foldingHeader(
    parts: Map<HeaderPart, Measurable>,
    constraints: Constraints,
    state: TopAppBarState,
    gap: Dp,
    margin: Dp,
): MeasureResult {
    val loose = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
    val start = margin.roundToPx()
    val edge = BarEdge.roundToPx()
    val navigation = parts.getValue(HeaderPart.NAVIGATION).measure(loose)
    val actions = parts.getValue(HeaderPart.ACTIONS).measure(loose)
    val end = constraints.maxWidth - edge - actions.width
    val big = parts.getValue(HeaderPart.BIG_TITLE).measure(loose.endingAt(end - start))
    val smallStart = edge + SmallTitleStart.roundToPx()
    val small = parts[HeaderPart.SMALL_TITLE]?.measure(loose.endingAt(end - smallStart))

    val toolbar = ToolbarHeight.roundToPx()
    val fold = gap.roundToPx() + big.height + TitleBottom.roundToPx()

    if (state.heightOffsetLimit != -fold.toFloat()) state.heightOffsetLimit = -fold.toFloat()

    val scrolled = -state.heightOffset.roundToInt().coerceIn(minimumValue = -fold, maximumValue = 0)
    val fraction = scrolled.toFloat() / fold
    val bigTop = toolbar + gap.roundToPx() - scrolled

    return layout(width = constraints.maxWidth, height = toolbar + fold - scrolled) {
        fun Placeable.placeCentered(
            x: Int,
            center: Int,
        ) = placeRelative(x = x, y = center - height / 2)

        big.placeRelativeWithLayer(x = start, y = bigTop) {
            alpha = (1f - fraction / HALF_FOLD).coerceAtLeast(0f)
        }

        small?.placeRelativeWithLayer(x = smallStart, y = (toolbar - small.height) / 2) {
            alpha = ((fraction - HALF_FOLD) / HALF_FOLD).coerceAtLeast(0f)
        }

        navigation.placeCentered(x = edge, center = toolbar / 2)
        // They ride up with the title and stop in the toolbar.
        actions.placeCentered(x = end, center = maxOf(a = toolbar / 2, b = bigTop + big.height / 2))
    }
}

private fun Constraints.endingAt(width: Int): Constraints =
    copy(maxWidth = width.coerceIn(minimumValue = 0, maximumValue = maxWidth))
