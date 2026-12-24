package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.VerticalSlider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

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
    )
}
