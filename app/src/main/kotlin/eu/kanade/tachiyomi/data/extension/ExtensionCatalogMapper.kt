package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.ExtensionStatus
import eu.kanade.tachiyomi.extension.FailedExtension
import eu.kanade.tachiyomi.extension.LoadFailure
import eu.kanade.tachiyomi.extension.LoadedExtension
import eu.kanade.tachiyomi.extension.UntrustedExtension
import eu.kanade.tachiyomi.extension.newestPerPackage
import eu.kanade.tachiyomi.extension.novel.InstalledNovelPlugin
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionLoadError
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSourceInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.online.HttpSource

/**
 * Turns the manager's lists into the rows of the extension list, as J2K's `ExtensionBottomPresenter` does. The lists
 * change one after the other, so a package that has just loaded can still be in the list it left; it gets one row.
 */
internal object ExtensionCatalogMapper {
    @Suppress("LongParameterList") // The manager's four lists, what relates them and the package times.
    fun extensions(
        installed: List<LoadedExtension>,
        untrusted: List<UntrustedExtension>,
        available: List<AvailableExtension>,
        statuses: Map<String, ExtensionStatus>,
        times: (String) -> PackageTimes,
        failed: List<FailedExtension> = emptyList(),
    ): List<ExtensionInfo> {
        val offered = available.newestPerPackage().associateBy { extension -> extension.pkgName }
        val loadedNames = installed.map { it.pkgName }.toSet()
        val waiting = untrusted.filter { extension -> extension.pkgName !in loadedNames }
        val notBroken = loadedNames + waiting.map { it.pkgName }
        val present = notBroken + failed.map { it.pkgName }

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
                    // Two sources of one id are one source to the app, and one switch in the details.
                    sources = extension.sources.distinctBy { source -> source.id }.map { source -> source.toInfo() },
                    repoUrl = status?.repoUrl,
                )
            }

        val blocked = waiting.map { extension -> extension.toInfo(offered[extension.pkgName]) }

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

        val broken =
            failed.filter { extension -> extension.pkgName !in notBroken }.map { extension ->
                val offer = offered[extension.pkgName]

                extension.toInfo(offer = offer, isAnyOffered = offered.isNotEmpty(), time = times(extension.pkgName))
            }

        return loaded + blocked + broken + installable
    }

    private fun Source.toInfo(): ExtensionSourceInfo =
        ExtensionSourceInfo(
            id = id,
            name = name,
            lang = language,
            isConfigurable = this is ConfigurableSource,
            baseUrl = (this as? HttpSource)?.baseUrl,
        )

    private fun InstalledNovelPlugin.toSource(): ExtensionSourceInfo =
        ExtensionSourceInfo(
            id = entry.sourceId,
            name = meta.name.ifBlank { id },
            lang = entry.language,
            isConfigurable = meta.pluginSettings != null,
            baseUrl = meta.site.ifBlank { null },
        )

    private fun UntrustedExtension.toInfo(offer: AvailableExtension?): ExtensionInfo =
        ExtensionInfo(
            id = pkgName,
            name = name,
            lang = offer?.lang.orEmpty(),
            versionName = versionName,
            state = ExtensionState.UNTRUSTED,
            iconUrl = offer?.iconUrl,
            isNsfw = offer?.isNsfw == true,
        )

    // Installed like any other, with an update when a repository has a newer one, and the reason it did not load.
    private fun FailedExtension.toInfo(
        offer: AvailableExtension?,
        isAnyOffered: Boolean,
        time: PackageTimes,
    ): ExtensionInfo {
        val hasUpdate =
            offer != null &&
                (offer.versionCode > versionCode || libVersion?.let { offer.libVersion > it } == true)

        return ExtensionInfo(
            id = pkgName,
            name = name,
            lang = offer?.lang.orEmpty(),
            versionName = versionName,
            state =
                when {
                    hasUpdate -> ExtensionState.HAS_UPDATE
                    offer == null && isAnyOffered -> ExtensionState.OBSOLETE
                    else -> ExtensionState.INSTALLED
                },
            iconUrl = offer?.iconUrl,
            isNsfw = isNsfw,
            installedAt = time.installedAt,
            updatedAt = time.updatedAt,
            loadError = failure.toLoadError(),
        )
    }

    private fun LoadFailure.toLoadError(): ExtensionLoadError =
        when (this) {
            LoadFailure.NotSigned -> {
                ExtensionLoadError.NOT_SIGNED
            }

            LoadFailure.MissingVersionName, is LoadFailure.UnsupportedLibVersion -> {
                ExtensionLoadError.UNSUPPORTED_VERSION
            }

            // The NSFW setting's refusal is never listed; the rest are a class that would not start.
            LoadFailure.NsfwNotAllowed,
            LoadFailure.MissingSourceClass,
            is LoadFailure.SourceClassFailed,
            is LoadFailure.UnknownSourceType,
            -> {
                ExtensionLoadError.COULD_NOT_LOAD
            }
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

                plugin.entry
                    .toInfo(if (hasUpdate) ExtensionState.HAS_UPDATE else ExtensionState.INSTALLED)
                    .copy(sources = listOf(plugin.toSource()), repoUrl = plugin.entry.repoUrl)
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
