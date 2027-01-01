package eu.kanade.tachiyomi.data.extension

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.feature.extensions.state.MissingSource
import eu.kanade.tachiyomi.feature.extensions.state.MissingSources
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest

/** The library's works, against the extensions and plugins that loaded and by source. */
@Inject
@ContributesBinding(AppScope::class)
class LibraryMissingSources(
    library: LibraryRepository,
    store: MigrationStore,
    manager: ExtensionManager,
    plugins: NovelPluginManager,
    startup: ExtensionStartup,
    @IoDispatcher ioDispatcher: CoroutineDispatcher,
) : MissingSources {
    @OptIn(ExperimentalCoroutinesApi::class)
    override val sources: Flow<List<MissingSource>> =
        flow {
            // Before it every source would look missing.
            startup.awaitFirstLoad()

            val extensions =
                combine(
                    flow = manager.available,
                    flow2 = manager.untrusted,
                    flow3 = manager.failed,
                ) { available, untrusted, failed ->
                    available to (untrusted.map { it.pkgName } + failed.map { it.pkgName }).toSet()
                }

            // What is installed and what the library holds only say when to look again.
            val changes =
                combine(
                    flow = extensions,
                    flow2 = manager.installed,
                    flow3 = plugins.installed,
                    flow4 = library.getLibraryKeysStream(),
                ) { offered, _, _, _ -> offered }

            emitAll(
                changes.mapLatest { (available, blocked) ->
                    MissingSourceMapper.sources(
                        works = store.libraryWorks(),
                        available = available,
                        blockedPackages = blocked,
                    )
                },
            )
        }.distinctUntilChanged().flowOn(ioDispatcher)

    override val works: Flow<Map<Long, Int>> =
        library
            .getLibraryKeysStream()
            .map { keys -> keys.groupingBy { key -> key.sourceId }.eachCount() }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)
}
