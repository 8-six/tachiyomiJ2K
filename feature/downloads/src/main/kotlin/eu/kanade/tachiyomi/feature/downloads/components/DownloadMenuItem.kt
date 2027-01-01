package eu.kanade.tachiyomi.feature.downloads.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

/**
 * A row of the queue's menus. One without an [icon] is the heading of the rows under it, and an [isGroupStart]
 * one has a line over it, unless it is the first.
 */
@Immutable
internal data class DownloadMenuItem(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int? = null,
    val isGroupStart: Boolean = false,
    val isDestructive: Boolean = false,
)
