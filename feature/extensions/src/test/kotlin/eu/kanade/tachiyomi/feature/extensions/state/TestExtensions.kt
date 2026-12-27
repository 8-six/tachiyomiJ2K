package eu.kanade.tachiyomi.feature.extensions.state

import eu.kanade.tachiyomi.core.domain.WorkKey

@Suppress("LongParameterList") // One default per field, so each test sets only what it checks.
internal fun extension(
    name: String,
    state: ExtensionState = ExtensionState.AVAILABLE,
    lang: String = "en",
    kind: ExtensionKind = ExtensionKind.MANGA,
    isNsfw: Boolean = false,
    installedAt: Long = 0L,
    updatedAt: Long = 0L,
): ExtensionInfo =
    ExtensionInfo(
        id = "eu.kanade.tachiyomi.extension.$lang.${name.lowercase().filter(Char::isLetterOrDigit)}",
        name = name,
        lang = lang,
        versionName = "1.4.12",
        state = state,
        kind = kind,
        isNsfw = isNsfw,
        installedAt = installedAt,
        updatedAt = updatedAt,
    )

internal fun missing(
    name: String,
    works: Int = 1,
): MissingSource =
    MissingSource(
        id = name.hashCode().toLong(),
        name = name,
        works = List(works) { index -> WorkKey(sourceId = name.hashCode().toLong(), path = "/work/$index") },
    )

internal fun details(
    info: ExtensionInfo,
    isShared: Boolean = true,
    sources: List<ExtensionSourceInfo> = listOf(source(id = 1L, name = info.name)),
    repoUrl: String? = null,
): ExtensionDetails =
    ExtensionDetails(
        info = info,
        packageName = info.id,
        isShared = isShared,
        sources = sources,
        repoUrl = repoUrl,
    )

@Suppress("LongParameterList") // The fields a source test varies all sit in one row.
internal fun source(
    id: Long,
    name: String,
    lang: String = "en",
    isEnabled: Boolean = true,
    isConfigurable: Boolean = false,
    baseUrl: String? = null,
): ExtensionSourceInfo =
    ExtensionSourceInfo(
        id = id,
        name = name,
        lang = lang,
        isEnabled = isEnabled,
        isConfigurable = isConfigurable,
        baseUrl = baseUrl,
    )
