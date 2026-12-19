package eu.kanade.tachiyomi.feature.settings.state

internal class FakeClearDatabaseSources(
    var sources: List<ClearDatabaseSource>,
) : ClearDatabaseSources {
    val clears = mutableListOf<Pair<Set<Long>, Boolean>>()

    override suspend fun load(): List<ClearDatabaseSource> = sources

    override suspend fun clear(
        sourceIds: Set<Long>,
        isKeepingRead: Boolean,
    ) {
        clears += sourceIds to isKeepingRead
        sources = sources.filterNot { source -> source.id in sourceIds }
    }
}
