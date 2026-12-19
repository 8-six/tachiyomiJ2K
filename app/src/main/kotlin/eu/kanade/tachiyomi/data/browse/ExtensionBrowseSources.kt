package eu.kanade.tachiyomi.data.browse

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The installed extensions, the installed LNReader plugins and Local, as Browse lists them. */
@Inject
@ContributesBinding(AppScope::class)
class ExtensionBrowseSources(
    private val extensions: ExtensionManager,
    private val plugins: NovelPluginManager,
    localStrings: LocalSourceStrings,
) : BrowseSources {
    private val localName = localStrings.sourceName

    override val sources: Flow<List<BrowseSource>> =
        combine(
            flow = extensions.installed,
            flow2 = extensions.available,
            flow3 = plugins.installed,
        ) { installed, available, novels ->
            browseSourcesOf(
                extensions = installed,
                available = available,
                plugins = novels,
                localName = localName,
            )
        }

    override fun packageOf(sourceId: Long): String? =
        extensionKeyOf(sourceId = sourceId, extensions = extensions.installed.value, plugins = plugins.installed.value)
}
