package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

/** A reader list row's stored values and the string resources that label them, in the same order. */
@Immutable
internal data class SettingsReaderOptionSpec(
    val values: List<Int>,
    @StringRes val labels: List<Int>,
)
