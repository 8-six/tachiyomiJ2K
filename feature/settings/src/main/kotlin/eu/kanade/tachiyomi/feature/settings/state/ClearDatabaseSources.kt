package eu.kanade.tachiyomi.feature.settings.state

/** The app's side of Clear database: the sources with non-library works and the clear itself. */
interface ClearDatabaseSources {
    suspend fun load(): List<ClearDatabaseSource>

    suspend fun clear(
        sourceIds: Set<Long>,
        isKeepingRead: Boolean,
    )
}
