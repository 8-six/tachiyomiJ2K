package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.extension.LoadedExtension
import eu.kanade.tachiyomi.extension.novel.InstalledNovelPlugin
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetails
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSourceInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.online.HttpSource

/**
 * Builds the details screen of one row of the list from what is installed. An untrusted extension is not loaded, so
 * it has no sources; [isSharedPackage] tells whether Android has a package of that name.
 */
internal object ExtensionDetailsMapper {
    private val ExtensionInfo.isOnDevice: Boolean
        get() = state != ExtensionState.AVAILABLE

    @Suppress("LongParameterList") // Each list of the managers is one input of the same lookup.
    fun details(
        info: ExtensionInfo?,
        installed: List<LoadedExtension>,
        plugins: List<InstalledNovelPlugin>,
        hiddenSources: Set<String>,
        isSharedPackage: (String) -> Boolean,
        repoUrls: Map<String, String> = emptyMap(),
    ): ExtensionDetails? {
        val pluginId = info?.run { id.removePrefix(AppExtensionsCatalog.PLUGIN_PREFIX) }
        val extension = installed.firstOrNull { loaded -> loaded.pkgName == info?.id }
        val plugin = plugins.firstOrNull { installedPlugin -> installedPlugin.id == pluginId }

        return when {
            info == null -> {
                null
            }

            pluginId != info.id && plugin != null -> {
                ExtensionDetails(
                    info = info,
                    packageName = plugin.id,
                    isShared = false,
                    sources = listOf(plugin.toSource(hiddenSources)),
                    repoUrl = repoRoot(plugin.entry.repoUrl),
                )
            }

            extension != null -> {
                ExtensionDetails(
                    info = info,
                    packageName = extension.pkgName,
                    isShared = extension.isShared,
                    // Two sources of one id are one source to the app, and one row on the screen.
                    sources =
                        extension.sources
                            .distinctBy { source -> source.id }
                            .map { source -> source.toInfo(hiddenSources) },
                    repoUrl = repoRoot(repoUrls[extension.pkgName]),
                )
            }

            pluginId == info.id && info.isOnDevice -> {
                ExtensionDetails(
                    info = info,
                    packageName = info.id,
                    isShared = isSharedPackage(info.id),
                    repoUrl = repoRoot(repoUrls[info.id]),
                )
            }

            else -> {
                null
            }
        }
    }

    private fun Source.toInfo(hiddenSources: Set<String>): ExtensionSourceInfo =
        ExtensionSourceInfo(
            id = id,
            name = name,
            lang = language,
            isEnabled = id.toString() !in hiddenSources,
            isConfigurable = this is ConfigurableSource,
            baseUrl = (this as? HttpSource)?.baseUrl,
        )

    private fun InstalledNovelPlugin.toSource(hiddenSources: Set<String>): ExtensionSourceInfo =
        ExtensionSourceInfo(
            id = entry.sourceId,
            name = meta.name.ifBlank { id },
            lang = entry.language,
            isEnabled = entry.sourceId.toString() !in hiddenSources,
            isConfigurable = meta.pluginSettings != null,
            baseUrl = meta.site.ifBlank { null },
        )
}

private val RepoUrl = Regex("""https://(?:raw\.githubusercontent\.com|github\.com)/([^/]+)/([^/]+)/.+""")

// J2K opens the repository behind an index file: a GitHub index path becomes its repository page.
internal fun repoRoot(url: String?): String? {
    val value = url?.takeIf { candidate -> candidate.isNotBlank() } ?: return null

    return RepoUrl.find(value)?.let { match ->
        val (user, repo) = match.destructured

        "https://github.com/$user/$repo"
    } ?: value
}
