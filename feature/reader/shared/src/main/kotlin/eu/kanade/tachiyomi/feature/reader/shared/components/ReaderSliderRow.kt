package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiSlider
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiIndent
import kotlin.math.roundToInt

// Holds the longest value, so the slider keeps its length while it moves.
private val ValueWidth = 40.sp

/**
 * A whole number on one line of a card: its name, the slider, [valueText] and an [action] after it. Sliders that stand
 * together share a [labelWidth], so they line up.
 */
@Suppress("LongParameterList") // The parts of a slider, with its name and the value in words.
@Composable
fun ReaderSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    valueText: String = value.toString(),
    isEnabled: Boolean = true,
    labelWidth: TextUnit = 0.sp,
    action: @Composable () -> Unit = {},
) {
    val spacing = LocalTachiSpacing.current
    val density = LocalDensity.current
    val slider = rememberWholeSlider(value = value, range = range)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .tachiCard()
                .heightIn(min = spacing.rowHeight)
                .tachiIndent()
                .padding(horizontal = TachiTokens.ListHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The slider says its name and its value in one stop of the screen reader.
        Text(
            text = label,
            modifier = Modifier.widthIn(min = with(density) { labelWidth.toDp() }).clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyLarge,
        )
        TachiSlider(
            state = slider,
            onValueChange = { moved ->
                val rounded = moved.roundToInt()

                slider.value = moved

                if (rounded != value) onValueChange(rounded)
            },
            modifier =
                Modifier.weight(1f).semantics {
                    contentDescription = label
                    stateDescription = valueText
                },
            enabled = isEnabled,
        )
        Text(
            text = valueText,
            modifier = Modifier.widthIn(min = with(density) { ValueWidth.toDp() }).clearAndSetSemantics {},
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.End,
            maxLines = 1,
        )
        action()
    }
}

@Composable
private fun rememberWholeSlider(
    value: Int,
    range: IntRange,
): SliderState {
    val currentValue by rememberUpdatedState(value)
    val slider = remember(range) { SliderState(value.toFloat(), 0, range.first.toFloat()..range.last.toFloat()) }

    LaunchedEffect(slider) {
        snapshotFlow { currentValue }.collect { stored -> slider.value = stored.toFloat() }
    }

    return slider
}
