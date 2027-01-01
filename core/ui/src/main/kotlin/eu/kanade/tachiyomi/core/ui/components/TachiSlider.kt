package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.VerticalSlider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

private val TickSpacing = 8.dp

/** The app's slider, never lower than a touch target. */
@Suppress("LongParameterList") // The state, its two callbacks and whether it takes input.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiSlider(
    state: SliderState,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier.sizeIn(minHeight = TachiTokens.TouchTarget),
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        track = { slider -> Track(state = slider, enabled = enabled) },
    )
}

/** [TachiSlider] standing up, from the top or from the bottom. */
@Suppress("LongParameterList")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiVerticalSlider(
    state: SliderState,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    topToBottom: Boolean = false,
) {
    VerticalSlider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier.sizeIn(minWidth = TachiTokens.TouchTarget),
        enabled = enabled,
        topToBottom = topToBottom,
        track = { slider -> Track(state = slider, enabled = enabled) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Track(
    state: SliderState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    SliderDefaults.Track(
        sliderState = state,
        modifier = modifier,
        enabled = enabled,
        drawTick = { offset, color ->
            if (hasRoomForTicks(length = size.maxDimension.toDp(), steps = state.steps)) {
                with(SliderDefaults) { drawStopIndicator(offset = offset, size = TickSize, color = color) }
            }
        },
    )
}

// Ticks this close touch each other and paint the rest of the track as if it were filled, so J2K drops them too.
internal fun hasRoomForTicks(
    length: Dp,
    steps: Int,
): Boolean = length / (steps + 1) >= TickSpacing
