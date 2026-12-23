package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** A font the user imported for the novel reader: its file [name] and the [label] the lists show. */
@Immutable
data class SettingsNovelFont(
    val name: String,
    val label: String,
) {
    /** What `novel_font` stores for it. */
    val preferenceValue: String
        get() = NOVEL_FONT_FILE_PREFIX + name
}
