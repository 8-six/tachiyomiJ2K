package eu.kanade.tachiyomi.feature.browse.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private val PageFadeHeight = 48.dp

/**
 * Material's scaffold with a sheet that follows the back gesture down to its [peekHeight]; Material's own stands still.
 * Its container is left clear, and the surface that moves with the finger draws the sheet. [sheetContent] reads how
 * many pixels of the sheet stand above the bottom edge.
 */
@Suppress("LongParameterList") // The sheet, its height and the slots of the scaffold.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowseSheetScaffold(
    state: BottomSheetScaffoldState,
    peekHeight: Dp,
    sheetContent: @Composable (shownHeight: () -> Float) -> Unit,
    topBar: @Composable () -> Unit,
    snackbarHost: @Composable (SnackbarHostState) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val sheetState = state.bottomSheetState
    var layoutHeight by remember { mutableIntStateOf(0) }

    BottomSheetScaffold(
        scaffoldState = state,
        sheetContent = {
            BrowseSheetSurface(sheetState = sheetState, peekHeight = peekHeight) {
                sheetContent { sheetState.offsetOrNull()?.let { top -> layoutHeight - top } ?: 0f }
            }
        },
        sheetPeekHeight = peekHeight,
        sheetDragHandle = null,
        sheetShape = RectangleShape,
        sheetContainerColor = Color.Transparent,
        sheetShadowElevation = 0.dp,
        modifier = modifier.onSizeChanged { size -> layoutHeight = size.height },
        topBar = topBar,
        snackbarHost = snackbarHost,
        content = content,
    )
}

/**
 * A page of the sheet, out of sight while no more than the resting height of the sheet shows: the resting sheet
 * reaches behind the system's bar, where its page would be drawn under the buttons.
 */
@Composable
internal fun BrowseSheetRisingPage(
    shownHeight: () -> Float,
    peekHeight: Dp,
    content: @Composable () -> Unit,
) {
    val restingHeight = peekHeight + LocalBottomBarPadding.current

    Box(
        modifier =
            Modifier.fillMaxSize().graphicsLayer {
                val risen = (shownHeight() - restingHeight.toPx()) / PageFadeHeight.toPx()

                alpha = risen.coerceIn(minimumValue = 0f, maximumValue = 1f)
            },
    ) {
        content()
    }
}

/** Calls [onClose] each time the open sheet comes back to rest. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowseSheetCloseEffect(
    sheetState: SheetState,
    onClose: () -> Unit,
) {
    val latestOnClose by rememberUpdatedState(onClose)

    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue }
            .drop(1)
            .filter { value -> value == SheetValue.PartiallyExpanded }
            .collect { latestOnClose() }
    }
}

// Once the gesture commits, the sheet goes on from where the finger left it.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowseSheetSurface(
    sheetState: SheetState,
    peekHeight: Dp,
    content: @Composable () -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val peekPixels = with(LocalDensity.current) { peekHeight.toPx() }
    var height by remember { mutableIntStateOf(0) }
    // Where the finger holds the top of the sheet, as the sheet's own offset counts it.
    var heldTop by remember { mutableStateOf<Float?>(null) }

    PredictiveBackHandler(enabled = sheetState.currentValue == SheetValue.Expanded) { gesture ->
        val start = sheetState.requireOffset()
        var isCommitted = false

        try {
            gesture.collect { event ->
                if (!isReduced) heldTop = start + (height - peekPixels) * event.progress
            }

            isCommitted = true
            // Not in the gesture's own coroutine, which ends as soon as the sheet is no longer expanded.
            scope.launch {
                try {
                    sheetState.partialExpand()
                } finally {
                    heldTop = null
                }
            }
        } finally {
            if (!isCommitted) heldTop = null
        }
    }

    Surface(
        shape = BottomSheetDefaults.ExpandedShape,
        color = BottomSheetDefaults.ContainerColor,
        shadowElevation = BottomSheetDefaults.Elevation,
        modifier =
            Modifier
                .onSizeChanged { size -> height = size.height }
                .graphicsLayer {
                    translationY = heldTop?.let { top -> (top - sheetState.requireOffset()).coerceAtLeast(0f) } ?: 0f
                },
        content = content,
    )
}
