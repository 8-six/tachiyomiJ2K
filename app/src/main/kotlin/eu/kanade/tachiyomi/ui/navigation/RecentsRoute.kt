package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class RecentsRoute(
    val mode: RecentsMode = RecentsMode.GROUPED,
) : NavKey
