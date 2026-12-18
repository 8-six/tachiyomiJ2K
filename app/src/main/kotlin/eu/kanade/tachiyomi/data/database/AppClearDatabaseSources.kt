package eu.kanade.tachiyomi.data.database

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.ClearDatabaseRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSource
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSources
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Clear database's sources: a source missing from the registry is J2K's stub, shown by its id as J2K does and
 * picked by "Select uninstalled sources".
 */
@Inject
@ContributesBinding(AppScope::class)
class AppClearDatabaseSources(
    database: TachiDatabase,
    private val registry: SourceRegistry,
    @IoDispatcher ioDispatcher: CoroutineDispatcher,
) : ClearDatabaseSources {
    private val repository = ClearDatabaseRepository(database = database, ioDispatcher = ioDispatcher)

    override suspend fun load(): List<ClearDatabaseSource> =
        repository.getNonLibrarySources().map { count ->
            val source = registry.get(count.sourceId)
            val isLocal = count.sourceId == LocalSource.ID
            val name =
                when {
                    source != null -> source.name
                    isLocal -> LocalSourceStrings().sourceName
                    else -> count.sourceId.toString()
                }

            ClearDatabaseSource(
                id = count.sourceId,
                name = name,
                works = count.works,
                isInstalled = source != null || isLocal,
            )
        }

    override suspend fun clear(
        sourceIds: Set<Long>,
        isKeepingRead: Boolean,
    ) {
        repository.clear(sourceIds = sourceIds, isKeepingRead = isKeepingRead)
    }
}
