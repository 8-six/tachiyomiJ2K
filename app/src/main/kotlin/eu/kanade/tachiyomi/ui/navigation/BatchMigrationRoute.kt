package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.serialization.Serializable

/** J2K's batch migration for the works picked in the library, kept as two parallel lists so the key saves. */
@Serializable
data class BatchMigrationRoute(
    val sourceIds: List<Long>,
    val paths: List<String>,
) : NavKey {
    val keys: List<WorkKey>
        get() = sourceIds.zip(paths) { sourceId, path -> WorkKey(sourceId = sourceId, path = path) }

    companion object {
        fun forWorks(keys: List<WorkKey>): BatchMigrationRoute =
            BatchMigrationRoute(sourceIds = keys.map(WorkKey::sourceId), paths = keys.map(WorkKey::path))
    }
}
