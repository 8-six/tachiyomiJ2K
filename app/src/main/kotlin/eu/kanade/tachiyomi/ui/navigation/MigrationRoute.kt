package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class MigrationRoute(
    val sourceId: Long,
    val path: String,
) : NavKey
