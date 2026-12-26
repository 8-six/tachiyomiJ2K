package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiRowStyle
import eu.kanade.tachiyomi.core.ui.components.TachiSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.R
import eu.kanade.tachiyomi.feature.reader.shared.ReaderBrightness

/** Names a group of settings; an [isTitle] one opens a part of the tab, above the names of its groups. */
@Composable
fun ReaderSheetHeading(
    text: String,
    modifier: Modifier = Modifier,
    isTitle: Boolean = false,
) {
    val spacing = LocalTachiSpacing.current

    Text(
        text = text,
        modifier =
            modifier
                .padding(start = spacing.large, top = spacing.medium, end = spacing.large, bottom = spacing.extraSmall)
                .semantics { heading() },
        style = if (isTitle) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
        color = if (isTitle) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun ReaderSwitchRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    TachiSwitchRow(
        isChecked = isChecked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        style = TachiRowStyle(edge = spacing.large, gap = spacing.medium),
    ) {
        Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

/** One choice out of [options], as chips that wrap where segmented buttons would cut the longer labels. */
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
fun <T> ReaderChoiceChips(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    ReaderChipRow(modifier = modifier.selectableGroup()) {
        options.forEach { option ->
            TachiFilterChip(
                label = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.semantics { role = Role.RadioButton },
            )
        }
    }
}

/** Chips that wrap at the sheet's edges, with room under them for what follows. */
@Composable
fun ReaderChipRow(
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    FlowRow(
        modifier = modifier.padding(start = spacing.large, end = spacing.large, bottom = spacing.small),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
        content = content,
    )
}

/** J2K's custom brightness: the switch, and the value while it is on. */
@Composable
fun ReaderBrightnessSettings(
    brightness: ReaderBrightness,
    onChange: (ReaderBrightness) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ReaderSwitchRow(
            label = stringResource(R.string.reader_custom_brightness),
            isChecked = brightness.isCustom,
            onCheckedChange = { isChecked -> onChange(brightness.copy(isCustom = isChecked)) },
        )
        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.reader_brightness),
                    range = ReaderBrightness.VALUES,
                ),
            value = brightness.value,
            onValueChange = { value -> onChange(brightness.copy(value = value)) },
            modifier = Modifier.testTag(READER_BRIGHTNESS_SLIDER_TAG),
            isEnabled = brightness.isCustom,
        )
    }
}

const val READER_BRIGHTNESS_SLIDER_TAG = "reader_brightness_slider"
