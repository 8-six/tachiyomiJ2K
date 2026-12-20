package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
 * J2K's fast scroller: a handle on the list's right edge that drags to an item and shows its chapter (or volume) in a
 * bubble, as the list does while it scrolls fast.
 */
@Suppress("LongMethod", "CognitiveComplexMethod", "CyclomaticComplexMethod") // Handle, detector and bubble.
@Composable
internal fun ChapterFastScroller(
    listState: LazyListState,
    labels: EntryScrollLabels,
    modifier: Modifier = Modifier,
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

    val latestHeight = rememberUpdatedState(heightPx)
    val latestScrollPosition = rememberUpdatedState(scrollPosition)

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

    val dragIndex = dragFraction.value?.let { fraction -> scrollIndexForFraction(fraction, labels.items.size) }
    val bubble by remember(labels) {
        derivedStateOf {
            val fraction = dragFraction.value

            if (fraction == null && !isFastScrolling) {
                EntryScrollBubble.Top
            } else {
                val index =
                    fraction?.let { value -> scrollIndexForFraction(value, labels.items.size) }
                        ?: listState.firstVisibleItemIndex

                labels.items.getOrNull(index) ?: EntryScrollBubble.Top
            }
        }
    }

    val isBubbleShown = dragFraction.value != null || isFastScrolling

    LaunchedEffect(dragIndex) {
        if (dragIndex != null) listState.scrollToItem(dragIndex)
    }

    Box(modifier = modifier.fillMaxSize().onSizeChanged { size -> heightPx = size.height }) {
        if (isScrollable && labels.items.isNotEmpty() && heightPx > 0) {
            val fraction = dragFraction.value ?: scrollPosition
            val maxTop = (heightPx - handleSizePx).coerceAtLeast(0f)
            val thumbTop = (fraction * maxTop).roundToInt()
            val thumbCenter = thumbTop + handleSizePx / 2f
            val isActive = dragFraction.value != null || isFastScrolling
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
                            .padding(end = 5.dp)
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(percent = 50),
                            ),
                )
            }

            if (isBubbleShown) {
                val bubbleY =
                    (thumbCenter - bubbleHeightPx / 2f)
                        .coerceIn(
                            minimumValue = 0f,
                            maximumValue = (heightPx - bubbleHeightPx).toFloat().coerceAtLeast(0f),
                        )

                ScrollBubble(
                    bubble = bubble,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset { IntOffset(x = 0, y = bubbleY.roundToInt()) }
                            .padding(end = 56.dp)
                            .onSizeChanged { size -> bubbleHeightPx = size.height }
                            .testTag(ENTRY_SCROLL_BUBBLE_TAG),
                )
            }

            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(x = 0, y = thumbTop) }
                        .size(HandleSize)
                        .testTag(ENTRY_FAST_SCROLLER_TAG)
                        .semantics { contentDescription = barLabel }
                        .pointerInput(listState) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val half = size.height / 2f
                                val maxTopPx = (latestHeight.value - handleSizePx).coerceAtLeast(0f)
                                val startFraction = dragFraction.value ?: latestScrollPosition.value
                                val startCenter = maxTopPx * startFraction + half
                                val centerForDown = startCenter + (down.position.y - half)

                                fun fractionFor(center: Float): Float =
                                    if (maxTopPx > 0f) {
                                        ((center - half) / maxTopPx)
                                            .coerceIn(minimumValue = 0f, maximumValue = 1f)
                                    } else {
                                        0f
                                    }

                                dragFraction.value = fractionFor(centerForDown)
                                down.consume()

                                try {
                                    var isPressed = true

                                    while (isPressed) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { pointer -> pointer.id == down.id }

                                        if (change == null || !change.pressed) {
                                            change?.consume()
                                            isPressed = false
                                        } else {
                                            val center = maxTopPx * (dragFraction.value ?: 0f) + half
                                            val finger = center + (change.position.y - half)

                                            dragFraction.value = fractionFor(finger)
                                            change.consume()
                                        }
                                    }
                                } finally {
                                    dragFraction.value = null
                                }
                            }
                        },
            ) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp, top = 4.dp, bottom = 4.dp)
                            .width(5.dp)
                            .fillMaxHeight()
                            .background(color = thumbColor, shape = RoundedCornerShape(percent = 50)),
                )
            }
        }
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
