package eu.kanade.tachiyomi.data.browse

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.local.LocalKindLocks
import eu.kanade.tachiyomi.data.local.lockAwareLocalSource
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.feature.browse.state.SourceCatalog
import eu.kanade.tachiyomi.feature.browse.state.SourceCatalogs
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import kotlinx.coroutines.CoroutineDispatcher

/** The installed extension sources and LNReader plugins, plus Local, which [SourceRegistry] does not hold. */
@Inject
@ContributesBinding(AppScope::class)
class AppSourceCatalogs(
    private val registry: SourceRegistry,
    private val plugins: NovelPluginManager,
    localRoots: LocalRoots,
    locks: LocalKindLocks,
    private val localStrings: LocalSourceStrings,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SourceCatalogs {
    private val localSource by lazy {
        lockAwareLocalSource(
            roots = localRoots,
            ioDispatcher = ioDispatcher,
            locks = locks,
            strings = localStrings,
        )
    }

    override fun catalog(sourceId: Long): SourceCatalog? {
        val source = if (sourceId == LocalSource.ID) localSource else registry.get(sourceId)

        return source?.let { found ->
            SourceCatalogAdapter(source = found, isConfigurable = isConfigurable(found), ioDispatcher = ioDispatcher)
        }
    }

    private fun isConfigurable(source: Source): Boolean =
        source is ConfigurableSource ||
            plugins.installed.value.any { plugin ->
                plugin.entry.sourceId == source.id && plugin.meta.pluginSettings != null
            }
}
