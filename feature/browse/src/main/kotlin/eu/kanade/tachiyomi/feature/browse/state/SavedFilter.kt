package eu.kanade.tachiyomi.feature.browse.state

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One changed filter of a search, kept by name rather than position so a saved search can be matched against another
 * source's filters. The serial names are J2K's, so `browse_search_history` and `saved_searches` read both ways.
 */
@Serializable
sealed interface SavedFilter {
    val name: String

    @Serializable
    @SerialName("checkbox")
    data class CheckBox(
        override val name: String,
        @SerialName("checked") val isChecked: Boolean,
    ) : SavedFilter

    @Serializable
    @SerialName("tristate")
    data class TriState(
        override val name: String,
        val state: Int,
    ) : SavedFilter

    @Serializable
    @SerialName("text")
    data class Text(
        override val name: String,
        val text: String,
    ) : SavedFilter

    @Serializable
    @SerialName("select")
    data class Select(
        override val name: String,
        val value: String,
    ) : SavedFilter

    @Serializable
    @SerialName("sort")
    data class Sort(
        override val name: String,
        val value: String,
        @SerialName("ascending") val isAscending: Boolean,
    ) : SavedFilter

    @Serializable
    @SerialName("group")
    data class Group(
        override val name: String,
        val children: List<SavedFilter>,
    ) : SavedFilter
}
