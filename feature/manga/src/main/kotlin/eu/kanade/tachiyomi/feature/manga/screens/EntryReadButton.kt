package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiExtendedFab
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryReread
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.ReadButtonSide
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Material's own margin for a floating button.
internal val ReadButtonMargin = 16.dp
private val SideRange = 0f..ReadButtonSide.entries.lastIndex.toFloat()

// How far ahead a flick looks for the side it was aimed at.
private const val FLING_SECONDS = 0.15f

/**
 * The bottom of the page, with [button] on its [side]. The button follows the finger along it and comes to rest at the
 * nearest side, and glides there when the side changes by itself.
 */
@Composable
internal fun ReadButtonSlot(
    side: ReadButtonSide,
    onMove: (ReadButtonSide) -> Unit,
    button: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val place = remember { Animatable(side.ordinal.toFloat()) }
    // The distance between two sides, known once the slot is measured.
    val step = remember { mutableFloatStateOf(1f) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f

    LaunchedEffect(side) { place.animateTo(targetValue = side.ordinal.toFloat(), animationSpec = spec) }

    Layout(
        content = {
            Box(
                modifier =
                    Modifier.draggable(
                        state =
                            rememberDraggableState { delta ->
                                val moved = place.value + delta * direction / step.floatValue

                                scope.launch { place.snapTo(moved.coerceIn(SideRange)) }
                            },
                        orientation = Orientation.Horizontal,
                        onDragStopped = { velocity ->
                            val speed = velocity * direction / step.floatValue
                            val nearest = ReadButtonSide.nearest(place.value + speed * FLING_SECONDS)

                            onMove(nearest)
                            place.animateTo(
                                targetValue = nearest.ordinal.toFloat(),
                                animationSpec = spec,
                                initialVelocity = speed,
                            )
                        },
                    ),
            ) { button() }
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = scaled(ReadButtonMargin)),
    ) { measurables, constraints ->
        val placeable = measurables.single().measure(constraints.copy(minWidth = 0))
        val room = (constraints.maxWidth - placeable.width).coerceAtLeast(0)

        layout(width = constraints.maxWidth, height = placeable.height) {
            step.floatValue = (room / SideRange.endInclusive).coerceAtLeast(1f)
            placeable.placeRelative(x = (room * place.value / SideRange.endInclusive).roundToInt(), y = 0)
        }
    }
}

/**
 * The [ReadButton] in its [ReadButtonSlot] at the bottom of the page. It takes no height while it is gone, and grows
 * and shrinks in place whatever else comes up at the bottom.
 */
@Suppress("LongParameterList") // What it reads, how it shows and where it ends up.
@Composable
internal fun FloatingReadButton(
    state: EntryUiState,
    actions: EntryActions,
    isShown: Boolean,
    isExpanded: Boolean,
    /** The size it takes of the page, without its margin. */
    onPlace: (IntSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme

    Box(modifier = modifier.padding(bottom = scaled(ReadButtonMargin)).onSizeChanged(onPlace)) {
        ReadButtonSlot(
            side = state.readButtonSide,
            onMove = { side -> actions.onListEvent(EntryListEvent.ReadButtonMoved(side)) },
        ) {
            AnimatedVisibility(
                visible = isShown,
                enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                state.readingTarget?.let { target ->
                    ReadButton(
                        target = target,
                        actions = actions,
                        isExpanded = isExpanded,
                    )
                }
            }
        }
    }
}

/** It floats over the last chapters, with no room kept under them: [ReadButtonSlot] lets it be dragged off them. */
@Composable
internal fun ReadButton(
    target: EntryReadingTarget,
    actions: EntryActions,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = true,
) {
    ReadAction(target = target, actions = actions) { label, onClick ->
        // As J2K, the floating button shows the chapter alone; what a tap does is still read out.
        val number = target.number?.takeIf { target.reread == EntryReread.NONE }
        val shown = number?.let { stringResource(R.string.entry_chapter_number, it) } ?: label

        TachiExtendedFab(
            expanded = isExpanded,
            onClick = onClick,
            label = shown,
            description = label,
            icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
            modifier = modifier.testTag(ENTRY_READ_BUTTON_TAG),
        )
    }
}

/** The read button of the header's own pane, which has room for it, so nothing floats over the chapters. */
@Composable
internal fun HeaderReadButton(
    target: EntryReadingTarget,
    actions: EntryActions,
    modifier: Modifier = Modifier,
) {
    ReadAction(target = target, actions = actions) { label, onClick ->
        TachiButton(text = label, onClick = onClick, modifier = modifier.testTag(ENTRY_READ_BUTTON_TAG))
    }
}

// J2K's button says "Start reading" before any progress, then names the chapter it continues.
@Composable
private fun ReadAction(
    target: EntryReadingTarget,
    actions: EntryActions,
    button: @Composable (label: String, onClick: () -> Unit) -> Unit,
) {
    var isAsking by remember { mutableStateOf(false) }
    val open = { actions.onChapterClick(target.chapterPath) }
    val reset = { actions.onWorkEvent(EntryWorkEvent.RereadStarted(then = open)) }

    val label =
        when {
            target.reread != EntryReread.NONE -> stringResource(R.string.entry_read_again)
            target.isFirst -> stringResource(R.string.entry_start_reading)
            target.number == null -> stringResource(R.string.entry_continue_reading)
            target.isResume -> stringResource(R.string.entry_continue_chapter, target.number)
            else -> stringResource(R.string.entry_read_chapter, target.number)
        }

    button(label) {
        when (target.reread) {
            EntryReread.NONE -> open()
            EntryReread.ASK -> isAsking = true
            EntryReread.RESET -> reset()
        }
    }

    if (isAsking) {
        RereadDialog(
            onReset = {
                isAsking = false
                reset()
            },
            onKeep = {
                isAsking = false
                open()
            },
            onDismiss = { isAsking = false },
        )
    }
}

// J2K asks before it marks a finished work unread; "No" opens the first chapter and keeps the read marks.
@Composable
private fun RereadDialog(
    onReset: () -> Unit,
    onKeep: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.entry_reread_title)) },
        text = { Text(stringResource(R.string.entry_reread_message)) },
        confirmButton = { TachiTextButton(onClick = onReset) { Text(stringResource(R.string.entry_reread_reset)) } },
        dismissButton = { TachiTextButton(onClick = onKeep) { Text(stringResource(R.string.entry_reread_keep)) } },
    )
}
