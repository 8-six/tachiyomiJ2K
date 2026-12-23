package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.ExtensionStatus
import eu.kanade.tachiyomi.extension.LoadedExtension
import eu.kanade.tachiyomi.extension.UntrustedExtension
import eu.kanade.tachiyomi.extension.newestPerPackage
import eu.kanade.tachiyomi.extension.novel.InstalledNovelPlugin
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState

/** Turns the manager's lists into the rows of the extension list, as J2K's `ExtensionBottomPresenter` does. */
internal object ExtensionCatalogMapper {
    fun extensions(
        installed: List<LoadedExtension>,
        untrusted: List<UntrustedExtension>,
        available: List<AvailableExtension>,
        statuses: Map<String, ExtensionStatus>,
        times: (String) -> PackageTimes,
    ): List<ExtensionInfo> {
        val offered = available.newestPerPackage().associateBy { extension -> extension.pkgName }
        val present = installed.map { it.pkgName }.toSet() + untrusted.map { it.pkgName }

        val loaded =
            installed.map { extension ->
                val status = statuses[extension.pkgName]
                val time = times(extension.pkgName)

                ExtensionInfo(
                    id = extension.pkgName,
                    name = extension.name,
                    lang = extension.lang,
                    versionName = extension.versionName,
                    state =
                        when {
                            status?.isObsolete == true -> ExtensionState.OBSOLETE
                            status?.hasUpdate == true -> ExtensionState.HAS_UPDATE
                            else -> ExtensionState.INSTALLED
                        },
                    iconUrl = offered[extension.pkgName]?.iconUrl,
                    isNsfw = extension.isNsfw,
                    installedAt = time.installedAt,
                    updatedAt = time.updatedAt,
                )
            }

        val blocked =
            untrusted.map { extension ->
                val offer = offered[extension.pkgName]

                ExtensionInfo(
                    id = extension.pkgName,
                    name = extension.name,
                    lang = offer?.lang.orEmpty(),
                    versionName = extension.versionName,
                    state = ExtensionState.UNTRUSTED,
                    iconUrl = offer?.iconUrl,
                    isNsfw = offer?.isNsfw == true,
                )
            }

        val installable =
            offered.values
                .filter { extension -> extension.pkgName !in present }
                .map { extension ->
                    ExtensionInfo(
                        id = extension.pkgName,
                        name = extension.name,
                        lang = extension.lang,
                        versionName = extension.versionName,
                        state = ExtensionState.AVAILABLE,
                        iconUrl = extension.iconUrl,
                        isNsfw = extension.isNsfw,
                        websiteUrl = extension.sources.firstOrNull { source -> source.baseUrl.isNotBlank() }?.baseUrl,
                    )
                }

        return loaded + blocked + installable
    }

    /** Installed plugins, with an update when an index offers a newer version, and the ones not installed yet. */
    fun plugins(
        installed: List<InstalledNovelPlugin>,
        index: List<NovelPluginEntry>,
    ): List<ExtensionInfo> {
        val newest =
            index
                .groupBy { entry -> entry.id }
                .mapValues { (_, entries) ->
                    entries.reduce { best, entry ->
                        if (NovelPluginEntry.compareVersions(a = entry.version, b = best.version) > 0) entry else best
                    }
                }

        val installedIds = installed.map { plugin -> plugin.id }.toSet()

        val present =
            installed.map { plugin ->
                val offer = newest[plugin.id]
                val hasUpdate =
                    offer != null && NovelPluginEntry.compareVersions(a = offer.version, b = plugin.entry.version) > 0

                plugin.entry.toInfo(if (hasUpdate) ExtensionState.HAS_UPDATE else ExtensionState.INSTALLED)
            }

        val installable =
            newest.values
                .filter { entry -> entry.id !in installedIds }
                .map { entry ->
                    entry.toInfo(ExtensionState.AVAILABLE).copy(websiteUrl = entry.site.takeIf { it.isNotBlank() })
                }

        return present + installable
    }

    private fun NovelPluginEntry.toInfo(state: ExtensionState): ExtensionInfo =
        ExtensionInfo(
            id = AppExtensionsCatalog.PLUGIN_PREFIX + id,
            name = name,
            lang = language,
            versionName = version,
            state = state,
            kind = ExtensionKind.NOVEL,
            iconUrl = iconUrl,
        )
}
