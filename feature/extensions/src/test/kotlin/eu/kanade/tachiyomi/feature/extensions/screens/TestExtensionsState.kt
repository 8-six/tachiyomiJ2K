package eu.kanade.tachiyomi.feature.extensions.screens

import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionLanguage
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.extension
import eu.kanade.tachiyomi.feature.extensions.state.missing
import eu.kanade.tachiyomi.feature.extensions.state.source
import java.util.Locale

internal val WEBTOONS = extension("Webtoons").copy(websiteUrl = "https://www.webtoons.com")
internal val OUTDATED = extension("MangaDex", ExtensionState.HAS_UPDATE, lang = "all")
internal val KOMGA = extension("Komga", ExtensionState.HAS_UPDATE, lang = "all")
internal val ROGUE = extension("Rogue Scans", ExtensionState.UNTRUSTED)
internal val MARE = missing("Maré Scans", works = 4)
private val GONE = extension("Old Reader", ExtensionState.OBSOLETE, lang = "pt")
internal val BATO_SOURCE = source(id = 11L, name = "Bato.to", isConfigurable = true, baseUrl = "https://bato.to")
internal val BATO =
    extension(
        name = "Bato.to",
        state = ExtensionState.INSTALLED,
        lang = "all",
        isNsfw = true,
        sources = listOf(BATO_SOURCE),
    )
private val ROYAL_ROAD = extension("Royal Road", kind = ExtensionKind.NOVEL)
private val ADULT = extension("Zine", isNsfw = true)
private val ENGLISH = ExtensionLanguage(lang = "en", items = listOf(ROYAL_ROAD, WEBTOONS, ADULT))
private val PORTUGUESE = ExtensionLanguage(lang = "pt", items = listOf(extension("Union Mangás", lang = "pt")))
private val SPANISH = ExtensionLanguage(lang = "es", items = List(12) { extension("Fuente $it", lang = "es") })

internal val EXTENSIONS_STATE =
    ExtensionsUiState(
        isLoading = false,
        groups =
            ExtensionGroups(
                untrusted = listOf(ROGUE),
                missing = listOf(MARE),
                installed = listOf(KOMGA, OUTDATED, GONE, BATO),
                available = listOf(ENGLISH, PORTUGUESE, SPANISH),
            ),
        locale = Locale.ENGLISH,
    )

internal val EXTENSIONS_STATE_PORTUGUESE =
    EXTENSIONS_STATE.copy(
        groups = EXTENSIONS_STATE.groups.copy(available = listOf(PORTUGUESE, ENGLISH, SPANISH)),
        locale = Locale.forLanguageTag("pt-BR"),
    )
