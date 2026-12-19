package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** J2K's Debug info, opened from Settings > Advanced. */
@Serializable
data object DebugInfoRoute : NavKey
