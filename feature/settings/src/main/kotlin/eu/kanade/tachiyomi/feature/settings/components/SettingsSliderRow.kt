package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.PluralsRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.settings.state.SettingsItem
import kotlin.math.roundToInt

/** The test tag of a slider row's slider, with the row's key after it. */
const val SETTINGS_SLIDER_TAG = "settings_slider_"

/**
 * J2K's slider preference: [range] in steps of [step], the value named by [labelRes]. The value is stored when the
 * finger lifts, so dragging across the range does not write every step.
 */
@Suppress("LongParameterList") // The row mirrors the M3 Slider, with the marks and the value's label.
@Composable
internal fun SettingsSliderRow(
    item: SettingsItem,
    value: Int,
    range: IntRange,
    defaultValue: Int,
    @PluralsRes labelRes: Int,
    onValueChange: (Int) -> Unit,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
    step: Int = 1,
) {
    val isModified = item.key in marks.modifiedKeys
    val title = stringResource(item.titleRes)
    val slider =
        remember(value, range) {
            SliderState(
                value.toFloat(),
                (range.last - range.first) / step - 1,
                range.first.toFloat()..range.last.toFloat(),
            )
        }

    val shown = slider.value.roundToInt()
    val spacing = LocalTachiSpacing.current

    SettingsHighlight(isHighlighted = item.key == marks.highlightKey, modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().tachiCard()) {
            ListItem(
                colors = tachiItemColors(),
                supportingContent =
                    item.summaryRes?.let { summary ->
                        { Text(text = stringResource(summary)) }
                    },
                trailingContent = {
                    SliderValue(
                        item = item,
                        label = pluralStringResource(id = labelRes, count = shown, shown),
                        defaultLabel = pluralStringResource(id = labelRes, count = defaultValue, defaultValue),
                        isModified = isModified,
                        marks = marks,
                    )
                },
            ) {
                SettingsTitle(item = item, isModified = isModified)
            }

            Slider(
                state = slider,
                onValueChange = { moved -> slider.value = moved },
                onValueChangeFinished = {
                    val picked = slider.value.roundToInt()

                    if (picked != value) onValueChange(picked)
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = TachiTokens.TouchTarget)
                        .padding(horizontal = spacing.medium)
                        .semantics { contentDescription = title }
                        .testTag(SETTINGS_SLIDER_TAG + item.key),
            )
        }
    }
}

@Composable
private fun SliderValue(
    item: SettingsItem,
    label: String,
    defaultLabel: String,
    isModified: Boolean,
    marks: SettingsMarks,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

        if (isModified) {
            RestoreButton(item = item, defaultLabel = defaultLabel, marks = marks)
        }
    }
}
