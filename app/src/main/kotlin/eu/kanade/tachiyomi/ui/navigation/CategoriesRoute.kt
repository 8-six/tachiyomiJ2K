package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** J2K's Edit categories. */
@Serializable
data class CategoriesRoute(
    /** The category whose dialog opens with the screen. */
    val editId: Long? = null,
) : NavKey
