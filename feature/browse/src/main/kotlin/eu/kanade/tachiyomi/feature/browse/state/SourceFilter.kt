package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable

/**
 * One filter of a source as the filter sheet edits it: the extension API's `Filter` kinds, as values. A list of them
 * keeps the source's order, so the app writes each state back onto a fresh copy of the source's own filters.
 */
@Immutable
sealed interface SourceFilter {
    val name: String

    data class Header(
        override val name: String,
    ) : SourceFilter

    data class Separator(
        override val name: String = "",
    ) : SourceFilter

    data class Text(
        override val name: String,
        val text: String = "",
    ) : SourceFilter

    data class CheckBox(
        override val name: String,
        val isChecked: Boolean = false,
    ) : SourceFilter

    data class TriState(
        override val name: String,
        val state: TriStateValue = TriStateValue.IGNORE,
    ) : SourceFilter

    data class Select(
        override val name: String,
        val options: List<String>,
        val selected: Int = 0,
    ) : SourceFilter

    data class Sort(
        override val name: String,
        val options: List<String>,
        val selection: SortSelection? = null,
    ) : SourceFilter

    data class Group(
        override val name: String,
        val children: List<SourceFilter>,
    ) : SourceFilter

    data class SortSelection(
        val index: Int,
        val isAscending: Boolean,
    )
}
