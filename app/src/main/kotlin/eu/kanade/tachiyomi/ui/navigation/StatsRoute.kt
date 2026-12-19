package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** J2K's Statistics page, opened from the main tabs' overflow menu. */
@Serializable
data object StatsRoute : NavKey
