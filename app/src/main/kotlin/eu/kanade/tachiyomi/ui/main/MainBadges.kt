package eu.kanade.tachiyomi.ui.main

import androidx.compose.runtime.Immutable

/** J2K's marks on the navigation items: a count of extension updates on Browse and a dot on Recents for the queue. */
@Immutable
data class MainBadges(
    val extensionUpdates: Int = 0,
    val hasDownloadQueue: Boolean = false,
)
