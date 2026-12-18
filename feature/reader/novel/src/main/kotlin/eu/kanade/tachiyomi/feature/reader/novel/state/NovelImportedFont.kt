package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable

/** A font the user imported, kept as [name] in the app's font folder at [path]. */
@Immutable
data class NovelImportedFont(
    val name: String,
    val path: String,
) {
    /** J2K's label: the file name without its extension, with underscores shown as spaces. */
    val displayName: String
        get() = name.substringBeforeLast('.').replace(oldChar = '_', newChar = ' ')
}
