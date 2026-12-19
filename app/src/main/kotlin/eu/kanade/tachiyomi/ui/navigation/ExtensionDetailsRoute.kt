package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The details of one installed extension or LNReader plugin, opened from the extension list. */
@Serializable
data class ExtensionDetailsRoute(
    val id: String,
) : NavKey
