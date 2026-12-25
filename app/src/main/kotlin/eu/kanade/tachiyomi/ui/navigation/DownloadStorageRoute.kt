package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The download storage; [isChoosing] opens the system's folder picker over it at once. */
@Serializable
data class DownloadStorageRoute(
    val isChoosing: Boolean = false,
) : NavKey
