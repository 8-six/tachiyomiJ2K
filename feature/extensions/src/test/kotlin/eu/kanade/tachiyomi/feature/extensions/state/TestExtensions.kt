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
    sources: List<ExtensionSourceInfo> = emptyList(),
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
        sources = sources,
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

internal fun source(
    id: Long,
    name: String,
    lang: String = "en",
    isConfigurable: Boolean = false,
    baseUrl: String? = null,
): ExtensionSourceInfo =
    ExtensionSourceInfo(
        id = id,
        name = name,
        lang = lang,
        isConfigurable = isConfigurable,
        baseUrl = baseUrl,
    )
