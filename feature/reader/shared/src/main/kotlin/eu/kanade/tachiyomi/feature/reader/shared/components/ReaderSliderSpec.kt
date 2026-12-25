package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.runtime.Immutable

/** A slider's name, its values, the step between its stops and how the chosen value is written over it. */
@Immutable
data class ReaderSliderSpec(
    val label: String,
    val range: IntRange,
    val step: Int = 1,
    val valueText: String? = null,
)
