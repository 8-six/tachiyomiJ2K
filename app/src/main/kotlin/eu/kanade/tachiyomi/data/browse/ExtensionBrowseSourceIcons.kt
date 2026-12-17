package eu.kanade.tachiyomi.data.browse

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.feature.browse.state.BrowseSourceIcons
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Icons from the repository indexes, which Coil caches; an extension no repository lists has none. */
@Inject
@ContributesBinding(AppScope::class)
class ExtensionBrowseSourceIcons(
    extensions: ExtensionManager,
    plugins: NovelPluginManager,
) : BrowseSourceIcons {
    override val icons: Flow<Map<Long, String>> =
        combine(
            flow = extensions.installed,
            flow2 = extensions.available,
            flow3 = plugins.installed,
        ) { installed, available, novels ->
            browseSourceIconsOf(extensions = installed, available = available, plugins = novels)
        }
}
