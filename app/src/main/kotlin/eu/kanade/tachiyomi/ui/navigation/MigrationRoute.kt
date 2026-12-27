package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class MigrationRoute(
    val sourceId: Long,
    val path: String,
    /** The cover color of the details page under the sheet, when that page takes its colors from it. */
    val accent: Int? = null,
) : NavKey
