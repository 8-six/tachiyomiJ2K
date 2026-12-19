package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** J2K's About page, opened from the main tabs' overflow menu. Settings shows it in place as its last section. */
@Serializable
data object AboutRoute : NavKey
