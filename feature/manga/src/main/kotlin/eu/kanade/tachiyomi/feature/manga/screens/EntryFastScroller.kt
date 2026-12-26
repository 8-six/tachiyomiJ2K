package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryScrollBubble
import eu.kanade.tachiyomi.feature.manga.state.EntryScrollLabels
import eu.kanade.tachiyomi.feature.manga.state.scrollFraction
import eu.kanade.tachiyomi.feature.manga.state.scrollIndexForFraction
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.roundToInt

const val ENTRY_FAST_SCROLLER_TAG = "entry_fast_scroller"
const val ENTRY_SCROLL_BUBBLE_TAG = "entry_scroll_bubble"

private val HandleSize = 48.dp
private val BubbleMaxWidth = 200.dp
private const val FAST_SCROLL_DP_PER_SECOND = 1_200f
private const val AVERAGE_ROW_DP = 72f
private const val NANOS_PER_SECOND = 1_000_000_000f

/**
 * J2K's fast scroller over [content], the list: a handle on its right edge that drags to an item and shows its chapter
 * (or volume) in a bubble, as the list does while it scrolls fast. A tap on the handle reaches the row under it, so the
 * gesture is read here, above the list and the handle, and claims the pointer only once it drags.
 */
@Suppress("LongMethod", "CognitiveComplexMethod", "CyclomaticComplexMethod") // Handle, detector and bubble.
@Composable
internal fun ChapterFastScroller(
    listState: LazyListState,
    labels: EntryScrollLabels,
    topSpace: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val handleSizePx = with(density) { HandleSize.toPx() }
    val rowHeightPx = with(density) { AVERAGE_ROW_DP.dp.toPx() }
    val fastThresholdPx = with(density) { FAST_SCROLL_DP_PER_SECOND.dp.toPx() }
    val barLabel = stringResource(R.string.entry_scroll_bar)

    var heightPx by remember { mutableIntStateOf(0) }
    var bubbleHeightPx by remember { mutableIntStateOf(0) }
    var isFastScrolling by remember { mutableStateOf(false) }
    val dragFraction = remember { mutableStateOf<Float?>(null) }

    val isScrollable by remember {
        derivedStateOf { listState.canScrollBackward || listState.canScrollForward }
    }

    val scrollPosition by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val first = info.visibleItemsInfo.firstOrNull { item -> item.index == listState.firstVisibleItemIndex }
            val offsetFraction =
                if (first != null && first.size > 0) {
                    listState.firstVisibleItemScrollOffset.toFloat() / first.size
                } else {
                    0f
                }

            scrollFraction(
                index = listState.firstVisibleItemIndex,
                offsetFraction = offsetFraction,
                itemCount = info.totalItemsCount,
            )
        }
    }

    val bounds = remember { HandleBounds() }
    val latestHeight = rememberUpdatedState(heightPx)
    val latestTopInset = rememberUpdatedState { with(density) { topSpace.calculateTopPadding().toPx() } }

    LaunchedEffect(key1 = listState, key2 = rowHeightPx, key3 = fastThresholdPx) {
        snapshotFlow { listState.isScrollInProgress }.collectLatest { isScrolling ->
            if (!isScrolling) {
                isFastScrolling = false
            } else {
                var lastIndex = listState.firstVisibleItemIndex
                var lastOffset = listState.firstVisibleItemScrollOffset
                var lastFrame = withFrameNanos { it }

                while (true) {
                    val now = withFrameNanos { it }
                    val index = listState.firstVisibleItemIndex
                    val offset = listState.firstVisibleItemScrollOffset
                    val seconds = (now - lastFrame) / NANOS_PER_SECOND

                    if (seconds > 0f) {
                        val moved = abs(index - lastIndex) * rowHeightPx + abs(offset - lastOffset)

                        isFastScrolling = moved / seconds >= fastThresholdPx
                    }

                    lastIndex = index
                    lastOffset = offset
                    lastFrame = now
                }
            }
        }
    }

    // The scroll and drag positions move every frame, so only layout reads them; composition reads what changes rarely.
    val isDragging by remember { derivedStateOf { dragFraction.value != null } }
    val bubble by remember(labels) {
        derivedStateOf {
            val fraction = dragFraction.value

            if (fraction == null && !isFastScrolling) {
                EntryScrollBubble.Top
            } else {
                val index =
                    fraction?.let { value -> scrollIndexForFraction(value, labels.items.size) }
                        ?: listState.firstIndexBelow(latestTopInset.value())

                labels.items.getOrNull(index) ?: EntryScrollBubble.Top
            }
        }
    }

    val isBubbleShown = isDragging || isFastScrolling

    LaunchedEffect(key1 = listState, key2 = labels) {
        snapshotFlow { dragFraction.value?.let { fraction -> scrollIndexForFraction(fraction, labels.items.size) } }
            .collectLatest { index ->
                // The bar lies over the top of the list: the row the bubble names lands under its bottom edge.
                if (index != null) listState.scrollToItem(index, -listState.coveredBy(latestTopInset.value()))
            }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .onPlaced { coordinates -> bounds.scroller = coordinates }
                .pointerInput(listState) {
                    dragFromHandle(
                        bounds = bounds,
                        onDrag = { y ->
                            val maxTopPx = (latestHeight.value - handleSizePx).coerceAtLeast(0f)
                            val top = y - latestTopInset.value() - handleSizePx / 2f

                            dragFraction.value =
                                if (maxTopPx >
                                    0f
                                ) {
                                    (top / maxTopPx).coerceIn(minimumValue = 0f, maximumValue = 1f)
                                } else {
                                    0f
                                }
                        },
                        onDragEnd = { dragFraction.value = null },
                    )
                },
    ) {
        content()

        val track = Modifier.matchParentSize().padding(topSpace)

        Box(modifier = track.onSizeChanged { size -> heightPx = size.height }) {
            if (isScrollable && heightPx > 0) {
                val thumbTop = {
                    val maxTop = (heightPx - handleSizePx).coerceAtLeast(0f)

                    ((dragFraction.value ?: scrollPosition) * maxTop).roundToInt()
                }

                val isActive = isDragging || isFastScrolling
                val thumbColor =
                    if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    }

                if (isActive) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = scaled(5.dp))
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(percent = 50),
                                ),
                    )
                }

                if (isBubbleShown) {
                    val bubblePlace = {
                        val bubbleY =
                            (thumbTop() + handleSizePx / 2f - bubbleHeightPx / 2f)
                                .coerceIn(
                                    minimumValue = 0f,
                                    maximumValue = (heightPx - bubbleHeightPx).toFloat().coerceAtLeast(0f),
                                )

                        IntOffset(x = 0, y = bubbleY.roundToInt())
                    }

                    ScrollBubble(
                        bubble = bubble,
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .offset { bubblePlace() }
                                .padding(end = 56.dp)
                                .onSizeChanged { size -> bubbleHeightPx = size.height }
                                .testTag(ENTRY_SCROLL_BUBBLE_TAG),
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset { IntOffset(x = 0, y = thumbTop()) }
                            .size(HandleSize)
                            .testTag(ENTRY_FAST_SCROLLER_TAG)
                            .semantics { contentDescription = barLabel }
                            .onPlaced { coordinates -> bounds.handle = coordinates },
                ) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = scaled(4.dp), top = scaled(4.dp), bottom = scaled(4.dp))
                                .width(5.dp)
                                .fillMaxHeight()
                                .background(color = thumbColor, shape = RoundedCornerShape(percent = 50)),
                    )
                }
            }
        }
    }
}

internal fun LazyListState.coveredBy(topInset: Float): Int =
    (topInset.roundToInt() - layoutInfo.beforeContentPadding).coerceAtLeast(0)

private fun LazyListState.firstIndexBelow(topInset: Float): Int {
    val covered = coveredBy(topInset)

    return layoutInfo.visibleItemsInfo.firstOrNull { item -> item.offset + item.size / 2 > covered }?.index
        ?: firstVisibleItemIndex
}

/** Where the scroller and its handle were last placed, to find a touch that starts on the handle. */
private class HandleBounds {
    var scroller: LayoutCoordinates? = null
    var handle: LayoutCoordinates? = null

    operator fun contains(position: Offset): Boolean {
        val parent = scroller?.takeIf { coordinates -> coordinates.isAttached }
        val child = handle?.takeIf { coordinates -> coordinates.isAttached }

        return parent != null && child != null && parent.localBoundingBoxOf(child).contains(position)
    }
}

// Read in the initial pass and nothing consumed before the slop: a tap stays with the row, a drag cancels its click.
private suspend fun PointerInputScope.dragFromHandle(
    bounds: HandleBounds,
    onDrag: (y: Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val start = if (down.position in bounds) awaitVerticalDrag(down) else null

        if (start != null) followDrag(start = start, onDrag = onDrag, onDragEnd = onDragEnd)
    }
}

private suspend fun AwaitPointerEventScope.awaitChange(id: PointerId): PointerInputChange? =
    awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { pointer -> pointer.id == id }

private suspend fun AwaitPointerEventScope.awaitVerticalDrag(down: PointerInputChange): PointerInputChange? {
    var change = awaitChange(down.id)

    while (change != null && change.pressed &&
        (change.position - down.position).getDistance() <= viewConfiguration.touchSlop
    ) {
        change = awaitChange(down.id)
    }

    return change?.takeIf { pointer ->
        val moved = pointer.position - down.position

        pointer.pressed && abs(moved.y) > abs(moved.x)
    }
}

private suspend fun AwaitPointerEventScope.followDrag(
    start: PointerInputChange,
    onDrag: (y: Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    var change: PointerInputChange? = start

    try {
        while (change != null && change.pressed) {
            change.consume()
            onDrag(change.position.y)
            change = awaitChange(start.id)
        }

        change?.consume()
    } finally {
        onDragEnd()
    }
}

@Composable
private fun ScrollBubble(
    bubble: EntryScrollBubble,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.widthIn(max = BubbleMaxWidth),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
    ) {
        Text(
            text = bubbleText(bubble),
            modifier = Modifier.padding(horizontal = scaled(12.dp), vertical = scaled(8.dp)),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
        )
    }
}

@ReadOnlyComposable
@Composable
private fun bubbleText(bubble: EntryScrollBubble): String =
    when (bubble) {
        EntryScrollBubble.Top -> {
            stringResource(R.string.entry_scroll_top)
        }

        is EntryScrollBubble.Chapter -> {
            bubble.number?.let { number -> stringResource(R.string.entry_chapter_number, number) } ?: bubble.title
        }

        is EntryScrollBubble.Volume -> {
            stringResource(R.string.entry_scroll_volume, bubble.number)
        }

        is EntryScrollBubble.Season -> {
            stringResource(R.string.entry_scroll_season, bubble.number)
        }

        is EntryScrollBubble.Tens -> {
            stringResource(R.string.entry_scroll_chapters, bubble.range)
        }

        is EntryScrollBubble.Missing -> {
            stringResource(R.string.entry_scroll_missing_range, bubble.range)
        }
    }
