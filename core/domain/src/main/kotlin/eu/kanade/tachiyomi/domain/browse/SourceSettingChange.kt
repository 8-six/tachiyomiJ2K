package eu.kanade.tachiyomi.domain.browse

/** A new value for one [SourceSettingItem], keyed by its [key]; the bridge that owns the setting stores it. */
sealed interface SourceSettingChange {
    val key: String

    /** A [SourceSettingItem.Switch] or [SourceSettingItem.Checkbox]. */
    data class Checked(
        override val key: String,
        val isChecked: Boolean,
    ) : SourceSettingChange

    data class Selected(
        override val key: String,
        val value: String,
    ) : SourceSettingChange

    data class MultiSelected(
        override val key: String,
        val values: Set<String>,
    ) : SourceSettingChange

    data class TextChanged(
        override val key: String,
        val text: String,
    ) : SourceSettingChange
}
