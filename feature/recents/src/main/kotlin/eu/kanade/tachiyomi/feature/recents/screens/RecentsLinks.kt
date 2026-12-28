package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork

/** The ways out of the Recents pages. */
@Immutable
data class RecentsLinks(
    val onWork: (RecentsWork) -> Unit = {},
    val onChapter: (RecentsWork, String) -> Unit = { _, _ -> },
    val onUpcoming: () -> Unit = {},
    val onHistory: () -> Unit = {},
    val onDownloads: () -> Unit = {},
)
