package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class ExtensionsRoute(
    val isUpdateAllRequested: Boolean = false,
) : NavKey
