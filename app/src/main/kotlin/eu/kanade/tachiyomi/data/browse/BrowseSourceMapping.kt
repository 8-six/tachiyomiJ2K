@file:Suppress("DEPRECATION") // Source.lang is J2K's language code, which the Browse sections and preferences use.

package eu.kanade.tachiyomi.data.browse

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.LoadedExtension
import eu.kanade.tachiyomi.extension.novel.InstalledNovelPlugin
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.local.LocalSource

private const val ALL_LANGUAGES = "all"
private const val LOCAL_LANGUAGE = "other"

/** Every source Browse lists: extension sources, LNReader plugin sources, then Local. */
internal fun browseSourcesOf(
    extensions: List<LoadedExtension>,
    available: List<AvailableExtension>,
    plugins: List<InstalledNovelPlugin>,
    localName: String,
): List<BrowseSource> {
    val repositories = available.associate { extension -> extension.pkgName to extension.repoUrl }

    return buildList {
        extensions.forEach { extension ->
            addAll(extensionSources(extension = extension, repository = repositories[extension.pkgName]))
        }

        plugins.forEach { plugin -> add(pluginSource(plugin)) }
        add(localSource(localName))
    }.distinctBy { source -> source.id }
}

/** The repository icon of each extension source and the index icon of each plugin source. */
internal fun browseSourceIconsOf(
    extensions: List<LoadedExtension>,
    available: List<AvailableExtension>,
    plugins: List<InstalledNovelPlugin>,
): Map<Long, String> {
    val icons = available.associate { extension -> extension.pkgName to extension.iconUrl }

    return buildMap {
        extensions.forEach { extension ->
            icons[extension.pkgName]?.takeIf { url -> url.isNotBlank() }?.let { url ->
                extension.sources.forEach { source -> put(source.id, url) }
            }
        }

        plugins.forEach { plugin ->
            plugin.entry.iconUrl
                ?.takeIf { url -> url.isNotBlank() }
                ?.let { url -> put(plugin.entry.sourceId, url) }
        }
    }
}

private fun extensionSources(
    extension: LoadedExtension,
    repository: String?,
): List<BrowseSource> {
    val isAllOnly = extension.sources.all { source -> source.lang == ALL_LANGUAGES }

    return extension.sources.map { source ->
        BrowseSource(
            id = source.id,
            name = source.name,
            language = source.lang,
            kind = MediaKind.MANGA,
            isNsfw = extension.isNsfw,
            isLatestSupported = source.supportsLatest,
            extensionLanguage = extension.lang,
            isExtensionAllOnly = isAllOnly,
            repository = repository,
            isConfigurable = source is ConfigurableSource,
        )
    }
}

private fun pluginSource(plugin: InstalledNovelPlugin): BrowseSource =
    BrowseSource(
        id = plugin.entry.sourceId,
        name = plugin.meta.name.ifBlank { plugin.id },
        language = plugin.entry.language,
        kind = MediaKind.NOVEL,
        isLatestSupported = true,
        repository = plugin.entry.repoUrl.ifBlank { null },
        isConfigurable = plugin.meta.pluginSettings != null,
    )

private fun localSource(name: String): BrowseSource =
    BrowseSource(
        id = LocalSource.ID,
        name = name,
        language = LOCAL_LANGUAGE,
        isLocal = true,
        isLatestSupported = true,
    )
