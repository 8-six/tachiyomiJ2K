package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlin.math.roundToInt

private const val REPEAT_MILLIS = 60L

// Holds the longest usual value, so the buttons of one row stand under those of the next.
private val ValueWidth = 64.sp

/**
 * A whole number on a card of [TachiCardGroups], with a button at each side of [valueText] to move it by [step] inside
 * [range]. A button held down goes on by itself. A screen reader changes the number on the row, as on a slider, or
 * with the buttons.
 */
@Suppress("LongParameterList") // The parts of a slider, with the value in words.
@Composable
fun TachiStepperRow(
    label: String,
    value: Int,
    range: IntRange,
    valueText: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
) {
    val spacing = LocalTachiSpacing.current
    val currentValue by rememberUpdatedState(value)
    val change = { target: Int -> if (target != currentValue) onValueChange(target) }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .tachiCard()
                .heightIn(min = maxOf(a = spacing.rowHeight, b = TachiTokens.TouchTarget))
                .readAsNumber(value = value, range = range, step = step, valueText = valueText, onSet = change)
                .tachiIndent()
                // The icon of the last button ends where the switches of the other rows do.
                .padding(
                    start = TachiTokens.ListHorizontalMargin,
                    end = TachiTokens.ListHorizontalMargin - (TachiTokens.TouchTarget - TachiTokens.Icon) / 2,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f).padding(vertical = spacing.itemVertical),
            style = MaterialTheme.typography.bodyLarge,
        )
        StepButton(
            painter = painterResource(R.drawable.ic_remove_24dp),
            label = stringResource(R.string.ui_decrease, label),
            valueText = valueText,
            isEnabled = value > range.first,
            onStep = { change(range.stopBefore(currentValue, step)) },
        )
        // The row and its buttons say the value.
        Text(
            text = valueText,
            modifier =
                Modifier
                    .widthIn(min = with(LocalDensity.current) { ValueWidth.toDp() })
                    .clearAndSetSemantics {},
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        StepButton(
            painter = rememberVectorPainter(Icons.Default.Add),
            label = stringResource(R.string.ui_increase, label),
            valueText = valueText,
            isEnabled = value < range.last,
            onStep = { change(range.stopAfter(currentValue, step)) },
        )
    }
}

// It has no tooltip: the row names it, and a long press repeats the step.
@Composable
private fun StepButton(
    painter: Painter,
    label: String,
    valueText: String,
    isEnabled: Boolean,
    onStep: () -> Unit,
) {
    val presses = remember { MutableInteractionSource() }
    val currentOnStep by rememberUpdatedState(onStep)
    val haptics = LocalHapticFeedback.current
    val holdMillis = LocalViewConfiguration.current.longPressTimeoutMillis
    var isRepeating by remember { mutableStateOf(false) }

    LaunchedEffect(presses, holdMillis) {
        presses.interactions.filterIsInstance<PressInteraction>().collectLatest { press ->
            when (press) {
                is PressInteraction.Press -> {
                    isRepeating = false
                    delay(holdMillis)
                    isRepeating = true

                    while (true) {
                        currentOnStep()
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        delay(REPEAT_MILLIS)
                    }
                }

                is PressInteraction.Cancel -> {
                    isRepeating = false
                }
            }
        }
    }

    TachiIconButton(
        // The finger that lifts after a hold also clicks, which is one step too many.
        onClick = { if (isRepeating) isRepeating = false else onStep() },
        modifier =
            Modifier
                .sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget)
                .semantics { stateDescription = valueText },
        enabled = isEnabled,
        interactionSource = presses,
    ) {
        Icon(painter = painter, contentDescription = label)
    }
}

// One stop of the screen reader, which moves the value as it does a slider's.
private fun Modifier.readAsNumber(
    value: Int,
    range: IntRange,
    step: Int,
    valueText: String,
    onSet: (Int) -> Unit,
): Modifier =
    semantics(mergeDescendants = true) {
        stateDescription = valueText
        progressBarRangeInfo =
            ProgressBarRangeInfo(
                current = value.toFloat(),
                range = range.first.toFloat()..range.last.toFloat(),
                steps = (range.last - range.first) / step - 1,
            )
        setProgress { target ->
            val picked = range.stopNear(target, step)

            onSet(picked)
            picked != value
        }
    }

// A stored value may stand between two stops; the first press then goes to the nearest one on that side.
private fun IntRange.stopAfter(
    value: Int,
    step: Int,
): Int = (first + ((value - first).floorDiv(step) + 1) * step).coerceIn(this)

private fun IntRange.stopBefore(
    value: Int,
    step: Int,
): Int = (first + (value - first - 1).floorDiv(step) * step).coerceIn(this)

private fun IntRange.stopNear(
    value: Float,
    step: Int,
): Int = (first + ((value - first) / step).roundToInt() * step).coerceIn(this)
