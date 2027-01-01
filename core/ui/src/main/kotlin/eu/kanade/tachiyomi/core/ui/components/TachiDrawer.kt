package eu.kanade.tachiyomi.core.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import kotlinx.coroutines.launch

const val DRAWER_STRIP_TAG = "drawer_strip"

@Suppress("ktlint:tachi:fixed-shape") // The handle of Material's sheet.
private val Handle = DpSize(width = 32.dp, height = 4.dp)
private val HandleTop = 8.dp
private const val HANDLE_ALPHA = 0.4f

// The icon in the room of a button.
private val ArrowEdge = 12.dp
private const val ARROW_OPEN_DEGREES = 180f

/**
 * A drawer that lies over the bottom of a tab page: closed, only its handle and [strip] stand above the navigation
 * bar. A pull or a tap on them opens it over the page up to the top of the room it is given, where [content] scrolls.
 * A pull down, the strip again and back close it. While [isShown] is false it waits below the screen.
 */
@Suppress("LongParameterList") // Its state and its two slots.
@Composable
fun TachiDrawer(
    state: TachiDrawerState,
    strip: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isShown: Boolean = true,
    content: @Composable () -> Unit,
) {
    val spec = sheetSpec()
    val gone by animateFloatAsState(targetValue = if (isShown) 0f else 1f, animationSpec = spec, label = "drawer")

    if (!isShown && gone == 1f) return

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val gesture = remember(state, spec, density) { DrawerGesture(state = state, spec = spec, density = density) }
    val open: (Boolean) -> Unit = { isOpening ->
        scope.launch {
            state.moveTo(stage = if (isOpening) TachiDrawerStage.OPEN else TachiDrawerStage.STRIP, spec = spec)
        }
    }

    BackHandler(enabled = state.isOpen) { open(false) }

    Column(
        modifier =
            modifier
                .drawerPlace(state = state, gone = { gone })
                .background(color = NavigationBarDefaults.containerColor, shape = sheetShape(MaterialTheme.shapes))
                .nestedScroll(gesture)
                .anchoredDraggable(state = state.drag, orientation = Orientation.Vertical, flingBehavior = gesture),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size -> state.stripHeight = size.height }
                        .clip(sheetShape(MaterialTheme.shapes))
                        .testTag(DRAWER_STRIP_TAG)
                        .tachiFold(isExpanded = state.isOpen, onExpandedChange = open),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier =
                        Modifier
                            .padding(top = scaled(HandleTop))
                            .size(Handle)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = HANDLE_ALPHA),
                                shape = CircleShape,
                            ),
                )
                strip()
            }

            if (state.isRevealed) Box(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}

/** The arrow of a strip that only opens its drawer: up while it is closed, and turned down once it is open. */
@Composable
fun TachiDrawerArrow(
    isOpen: Boolean,
    modifier: Modifier = Modifier,
) {
    val turn by animateFloatAsState(
        targetValue = if (isOpen) ARROW_OPEN_DEGREES else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "drawer arrow",
    )

    Icon(
        imageVector = Icons.Default.KeyboardArrowUp,
        contentDescription = null,
        modifier = modifier.padding(horizontal = scaled(ArrowEdge)).rotate(turn),
    )
}

@Composable
private fun sheetSpec(): AnimationSpec<Float> {
    val motion = MaterialTheme.motionScheme
    val isReduced = LocalReduceMotion.current

    return remember(motion, isReduced) {
        if (isReduced) motion.defaultSpatialSpec() else SheetMotionScheme(motion).defaultSpatialSpec()
    }
}

// The closed drawer stands above the navigation bar and follows it down as it hides, as `bottomBarPadding` does. It
// moves as a layer, so a pull measures nothing again.
@Composable
private fun Modifier.drawerPlace(
    state: TachiDrawerState,
    gone: () -> Float,
): Modifier {
    val bar = LocalBottomBarPadding.current
    val hidden = LocalBottomBarHidden.current
    val system = WindowInsets.navigationBars

    return fillMaxSize().layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)

        state.rest(closed = (placeable.height - state.stripHeight - bar.roundToPx()).coerceAtLeast(0).toFloat())

        layout(width = placeable.width, height = placeable.height) {
            placeable.placeWithLayer(x = 0, y = 0) {
                val closed = if (state.travel > 0f) state.offset / state.travel else 1f
                val follow = (bar.toPx() - system.getBottom(this)).coerceAtLeast(0f) * hidden() * closed

                translationY = state.offset + follow + gone() * (size.height - state.offset)
            }
        }
    }
}
