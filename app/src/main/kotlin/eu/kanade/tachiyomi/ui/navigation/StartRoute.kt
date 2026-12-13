package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The start screen. The first and, for now, only route. */
@Serializable
data object StartRoute : NavKey
