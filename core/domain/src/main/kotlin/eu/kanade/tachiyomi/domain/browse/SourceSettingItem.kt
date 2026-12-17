package eu.kanade.tachiyomi.domain.browse

/**
 * One row of a source's settings screen, from an extension's `getSourcePreferences()` or an LNReader plugin's
 * `pluginSettings`. The bridge that reads those owns parsing and storing; this is what the UI draws.
 */
sealed interface SourceSettingItem {
    val key: String
    val title: String
    val summary: String?
    val isEnabled: Boolean
    val isVisible: Boolean

    data class Text(
        override val key: String,
        override val title: String,
        override val summary: String? = null,
        override val isEnabled: Boolean = true,
        override val isVisible: Boolean = true,
    ) : SourceSettingItem

    data class Switch(
        override val key: String,
        override val title: String,
        val isChecked: Boolean,
        override val summary: String? = null,
        override val isEnabled: Boolean = true,
        override val isVisible: Boolean = true,
    ) : SourceSettingItem

    data class Checkbox(
        override val key: String,
        override val title: String,
        val isChecked: Boolean,
        override val summary: String? = null,
        override val isEnabled: Boolean = true,
        override val isVisible: Boolean = true,
    ) : SourceSettingItem

    /** [value] is null when the stored value is none of [options]. */
    data class Select(
        override val key: String,
        override val title: String,
        val options: List<SourceSettingOption>,
        val value: String?,
        override val summary: String? = null,
        override val isEnabled: Boolean = true,
        override val isVisible: Boolean = true,
    ) : SourceSettingItem

    data class MultiSelect(
        override val key: String,
        override val title: String,
        val options: List<SourceSettingOption>,
        val values: Set<String>,
        override val summary: String? = null,
        override val isEnabled: Boolean = true,
        override val isVisible: Boolean = true,
    ) : SourceSettingItem

    data class EditText(
        override val key: String,
        override val title: String,
        val text: String,
        override val summary: String? = null,
        override val isEnabled: Boolean = true,
        override val isVisible: Boolean = true,
    ) : SourceSettingItem
}
