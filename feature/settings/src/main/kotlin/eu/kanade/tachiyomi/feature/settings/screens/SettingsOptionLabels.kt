package eu.kanade.tachiyomi.feature.settings.screens

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptionSpec
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptions

/** Options stored as their position, as the enum rows and J2K's index lists are. */
internal fun indexed(
    @StringRes vararg labels: Int,
): SettingsReaderOptionSpec = SettingsReaderOptionSpec(values = labels.indices.toList(), labels = labels.toList())

internal fun Resources.labels(spec: SettingsReaderOptionSpec): SettingsReaderOptions =
    SettingsReaderOptions(values = spec.values, labels = spec.labels.map(::getString))

internal fun Resources.numbers(values: IntProgression): SettingsReaderOptions =
    SettingsReaderOptions(values = values.toList(), labels = values.map(Int::toString))

internal fun Resources.plurals(
    values: IntProgression,
    @PluralsRes labelRes: Int,
): SettingsReaderOptions =
    SettingsReaderOptions(
        values = values.toList(),
        labels = values.map { value -> getQuantityString(labelRes, value, value) },
    )

/** [unitRes] formats a value; zero reads "None", as J2K's padding, gap and duration sliders say. */
internal fun Resources.formatted(
    values: IntProgression,
    @StringRes unitRes: Int,
): SettingsReaderOptions =
    SettingsReaderOptions(
        values = values.toList(),
        labels = values.map { value -> if (value == 0) getString(R.string.none) else getString(unitRes, value) },
    )

internal fun Resources.durations(values: IntProgression): SettingsReaderOptions =
    SettingsReaderOptions(
        values = values.toList(),
        labels =
            values.map { minutes ->
                if (minutes == 0) {
                    getString(R.string.never)
                } else {
                    getQuantityString(R.plurals.minutes_plural, minutes, minutes)
                }
            },
    )

/** [formatRes] formats each stored value, divided by [divisor] for values stored in tenths or hundredths. */
internal fun Resources.scaled(
    values: IntRange,
    @StringRes formatRes: Int,
    divisor: Float? = null,
): SettingsReaderOptions =
    SettingsReaderOptions(
        values = values.toList(),
        labels =
            values.map { value ->
                if (divisor == null) getString(formatRes, value) else getString(formatRes, value / divisor)
            },
    )

/** A value the list does not offer, such as one an older version stored, shows the first option, as J2K does. */
internal fun SettingsReaderOptions.choice(
    stored: Int,
    default: Int,
): SettingsChoice =
    SettingsChoice(
        options = labels,
        selectedIndex = values.indexOf(stored).coerceAtLeast(0),
        defaultIndex = values.indexOf(default),
    )

/** The option the row shows as its value. */
internal val SettingsChoice.selectedLabel: String
    get() = options.getOrElse(selectedIndex) { "" }
