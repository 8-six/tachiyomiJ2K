package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptionSpec
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptions
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderState
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderToggle
import eu.kanade.tachiyomi.feature.settings.state.isOn
import eu.kanade.tachiyomi.feature.settings.state.value

// J2K's PageLayout values of the paged reader that the double page rows depend on.
private const val PAGE_LAYOUT_SINGLE = 0
private const val PAGE_LAYOUT_AUTOMATIC = 2

private val PAGE_LAYOUTS =
    indexed(R.string.single_page, R.string.double_pages, R.string.automatic_orientation, R.string.split_double_pages)

@Composable
internal fun ReaderSwitchRow(
    toggle: SettingsReaderToggle,
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsSwitchRow(
        item = toggle.item,
        checked = reader.isOn(toggle),
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.ReaderToggleChanged(toggle, isEnabled)) },
        marks = marks,
    )
}

@Composable
internal fun ReaderChoiceRow(
    choice: SettingsReaderChoice,
    options: SettingsReaderOptions,
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = choice.item,
        choice =
            SettingsChoice(
                options = options.labels,
                // A value the list does not offer, such as one an older version stored, shows the first option.
                selectedIndex = options.values.indexOf(reader.value(choice)).coerceAtLeast(0),
                defaultIndex = options.values.indexOf(choice.default),
            ),
        onSelect = { index -> onEvent(SettingsEvent.ReaderChoiceChanged(choice, options.values[index])) },
        marks = marks,
    )
}

@Composable
internal fun PageLayoutRows(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val layout = reader.value(SettingsReaderChoice.PAGE_LAYOUT)

    ReaderChoiceRow(
        choice = SettingsReaderChoice.PAGE_LAYOUT,
        options = labeledOptions(PAGE_LAYOUTS),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )

    if (layout == PAGE_LAYOUT_AUTOMATIC) {
        SettingsInfoText(textRes = R.string.automatic_can_still_switch)
        ReaderSwitchRow(
            toggle = SettingsReaderToggle.AUTOMATIC_SPLITS,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }

    if (layout != PAGE_LAYOUT_SINGLE) {
        ReaderSwitchRow(
            toggle = SettingsReaderToggle.INVERT_DOUBLE_PAGES,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }
}

@Composable
@ReadOnlyComposable
internal fun labeledOptions(spec: SettingsReaderOptionSpec): SettingsReaderOptions =
    SettingsReaderOptions(values = spec.values, labels = spec.labels.map { label -> stringResource(label) })

@Composable
@ReadOnlyComposable
internal fun pluralOptions(
    values: IntProgression,
    @PluralsRes labelRes: Int,
): SettingsReaderOptions =
    SettingsReaderOptions(
        values = values.toList(),
        labels = values.map { value -> pluralStringResource(id = labelRes, count = value, value) },
    )

/** [unitRes] formats a value; zero reads [zeroRes], as J2K's padding, gap and duration sliders say. */
@Composable
@ReadOnlyComposable
internal fun formattedOptions(
    values: IntProgression,
    @StringRes unitRes: Int,
    @StringRes zeroRes: Int = R.string.none,
): SettingsReaderOptions =
    SettingsReaderOptions(
        values = values.toList(),
        labels = values.map { value -> if (value == 0) stringResource(zeroRes) else stringResource(unitRes, value) },
    )

@Composable
@ReadOnlyComposable
internal fun durationOptions(values: IntProgression): SettingsReaderOptions =
    SettingsReaderOptions(
        values = values.toList(),
        labels =
            values.map { minutes ->
                if (minutes == 0) {
                    stringResource(R.string.never)
                } else {
                    pluralStringResource(id = R.plurals.minutes_plural, count = minutes, minutes)
                }
            },
    )

// As in J2K, the cutout rows show only on a screen that has a cutout.
@Composable
internal fun hasDisplayCutout(): Boolean {
    val insets = WindowInsets.displayCutout
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current

    return insets.getTop(density) + insets.getBottom(density) + insets.getLeft(density, direction) +
        insets.getRight(density, direction) > 0
}

/** Options stored as their position, as the enum rows and J2K's index lists are. */
internal fun indexed(
    @StringRes vararg labels: Int,
): SettingsReaderOptionSpec = SettingsReaderOptionSpec(values = labels.indices.toList(), labels = labels.toList())
