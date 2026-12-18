package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The export waiting for the user to pick where the book goes; [fileName] is what the file creator suggests. */
@Immutable
data class EntryEpubRequest(
    val fileName: String,
    val chapterPaths: List<String>,
)
