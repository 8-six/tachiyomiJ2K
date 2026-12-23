package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.serialization.Serializable

/** J2K's Edit categories for the library tab of [kind]. */
@Serializable
data class CategoriesRoute(
    val kind: MediaKind = MediaKind.MANGA,
    /** The category whose dialog opens with the screen. */
    val editId: Long? = null,
) : NavKey
