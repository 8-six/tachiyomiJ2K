package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The extension and LNReader plugin repositories, opened from the extension list. */
@Serializable
data class ReposRoute(
    val addUrl: String? = null,
) : NavKey
