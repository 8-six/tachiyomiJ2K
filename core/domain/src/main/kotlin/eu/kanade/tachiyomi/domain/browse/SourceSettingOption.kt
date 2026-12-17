package eu.kanade.tachiyomi.domain.browse

/** One entry of a list preference: [label] is shown, [value] is stored. */
data class SourceSettingOption(
    val label: String,
    val value: String,
)
