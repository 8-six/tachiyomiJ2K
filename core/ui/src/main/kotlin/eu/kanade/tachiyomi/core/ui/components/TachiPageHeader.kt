// The title moves over a bar with a fixed height.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import kotlin.math.roundToInt

// J2K's expanded app bar: the 56 dp toolbar, then the big title 52 dp below it with 12 dp under it, so it starts where
// the tabs' titles do. A short window keeps the title 12 dp under the toolbar.
private val TitleGap = 52.dp
private val ShortTitleGap = 12.dp
private val ShortWindow = 600.dp

// Beside the way back, as in J2K off its main pages and in the app's other toolbars.
private val SmallTitleStart = 52.dp

// The toolbar title comes in over the second half of the fold.
private const val SMALL_FADE_FROM = 0.5f

/** The header of a page with a way back: the toolbar row stays, and the big title under it folds into it. */
@Suppress("LongParameterList") // The slots of the M3 top bar.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TachiPageHeader(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    isTinted: Boolean = true,
) {
    val state = scrollBehavior.state
    val resting = MaterialTheme.colorScheme.surface
    val scrolled = if (isTinted) MaterialTheme.colorScheme.surfaceContainer else resting
    // Composed only once the fold is under way, so the page holds one title at rest.
    val isSmallTitleShown by remember(state) { derivedStateOf { state.collapsedFraction > SMALL_FADE_FROM } }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .drawBehind { drawRect(lerp(start = resting, stop = scrolled, fraction = state.collapsedFraction)) }
                .windowInsetsPadding(TopAppBarDefaults.windowInsets),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(ToolbarHeight).padding(horizontal = 4.dp)) {
            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                ToolbarNavigation(icon = navigationIcon)
            }

            if (isSmallTitleShown) {
                Text(
                    text = title,
                    style = toolbarTitleStyle(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = SmallTitleStart, end = ToolbarHeight)
                            .graphicsLayer {
                                alpha = (state.collapsedFraction - SMALL_FADE_FROM) / (1f - SMALL_FADE_FROM)
                            },
                )
            }

            Row(modifier = Modifier.align(Alignment.CenterEnd), content = actions)
        }

        FoldingTitle(title = title, scrollBehavior = scrollBehavior)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoldingTitle(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val state = scrollBehavior.state
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val isShort = windowHeight > 0 && with(LocalDensity.current) { windowHeight.toDp() } < ShortWindow

    Text(
        text = title,
        style = if (isShort) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier
                .fillMaxWidth()
                .clipToBounds()
                .foldWith(state)
                .padding(
                    start = TachiTokens.ListHorizontalMargin,
                    end = scaled(12.dp),
                    top = if (isShort) ShortTitleGap else TitleGap,
                    bottom = 12.dp,
                )
                // After the padding, so the heading is the title and not the space around it.
                .semantics { heading() },
    )
}

// The title slides up and fades as the bar folds. Reading the offset in layout keeps scrolling free of recomposition.
@OptIn(ExperimentalMaterial3Api::class)
private fun Modifier.foldWith(state: TopAppBarState): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val limit = -placeable.height.toFloat()

        if (state.heightOffsetLimit != limit) state.heightOffsetLimit = limit

        val height =
            (placeable.height + state.heightOffset)
                .roundToInt()
                .coerceIn(minimumValue = 0, maximumValue = placeable.height)

        layout(constraints.maxWidth, height) {
            placeable.placeWithLayer(x = 0, y = height - placeable.height) { alpha = 1f - state.collapsedFraction }
        }
    }
