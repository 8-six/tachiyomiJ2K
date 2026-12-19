package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.runtime.Immutable

/** The stored values of a reader list row and their labels, in the same order. */
@Immutable
internal data class SettingsReaderOptions(
    val values: List<Int>,
    val labels: List<String>,
)
