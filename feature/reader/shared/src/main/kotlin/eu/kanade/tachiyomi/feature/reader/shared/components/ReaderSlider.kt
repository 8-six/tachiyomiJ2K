package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiSlider
import kotlin.math.roundToInt

/** A whole-number setting: its name, the value over the slider's end, and the slider under both. */
@Composable
fun ReaderSlider(
    spec: ReaderSliderSpec,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val range = spec.range
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val steps = spec.step.takeIf { step -> step > 1 }?.let { step -> (range.last - range.first) / step - 1 } ?: 0
    val slider =
        remember(range, steps) { SliderState(value.toFloat(), steps, range.first.toFloat()..range.last.toFloat()) }

    LaunchedEffect(slider) {
        snapshotFlow { currentValue }.collect { stored -> slider.value = stored.toFloat() }
    }

    val spacing = LocalTachiSpacing.current

    Column(modifier = modifier.padding(start = spacing.large, top = spacing.small, end = spacing.large)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = spec.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(text = spec.valueText ?: value.toString(), style = MaterialTheme.typography.labelLarge)
        }

        TachiSlider(
            state = slider,
            onValueChange = { moved ->
                val rounded = moved.roundToInt()

                slider.value = moved

                if (rounded != currentValue) currentOnValueChange(rounded)
            },
            modifier =
                Modifier.sizeIn(minHeight = TachiTokens.TouchTarget).semantics { contentDescription = spec.label },
            enabled = isEnabled,
        )
    }
}
