package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.runtime.Immutable

/**
 * The labels of a row that holds a set, J2K's multi-select list. [noneLabel] shows when nothing is picked, and
 * [defaultIndices] name the default in the restore button's description.
 */
@Immutable
internal data class SettingsMultiChoice(
    val options: List<String>,
    val selectedIndices: Set<Int>,
    val defaultIndices: Set<Int>,
    val noneLabel: String,
)

internal fun SettingsMultiChoice.label(indices: Set<Int>): String =
    options
        .filterIndexed { index, _ -> index in indices }
        .ifEmpty { listOf(noneLabel) }
        .joinToString()
