package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork

/** The ways out of the Recents pages, and the [overflowItems] of the app at the end of the tab's menu. */
@Immutable
data class RecentsLinks(
    val onWork: (RecentsWork) -> Unit = {},
    val onChapter: (RecentsWork, String) -> Unit = { _, _ -> },
    val onUpcoming: () -> Unit = {},
    val onHistory: () -> Unit = {},
    val onDownloads: () -> Unit = {},
    val overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
)
