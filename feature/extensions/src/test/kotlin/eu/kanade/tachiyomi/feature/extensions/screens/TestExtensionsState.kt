package eu.kanade.tachiyomi.feature.extensions.screens

import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSection
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import eu.kanade.tachiyomi.feature.extensions.state.InstalledOrder
import eu.kanade.tachiyomi.feature.extensions.state.extension

internal val WEBTOONS = extension("Webtoons")
private val MANGA_DEX = extension("MangaDex", ExtensionState.HAS_UPDATE, lang = "all")
private val KOMGA = extension("Komga", ExtensionState.HAS_UPDATE, lang = "all")
private val ROGUE = extension("Rogue Scans", ExtensionState.UNTRUSTED)
private val GONE = extension("Old Reader", ExtensionState.OBSOLETE, lang = "pt")
internal val BATO = extension(name = "Bato.to", state = ExtensionState.INSTALLED, lang = "all", isNsfw = true)
private val ROYAL_ROAD = extension("Royal Road", lang = "en", kind = ExtensionKind.NOVEL)
private val UNION = extension("Union Mangás", lang = "pt")

internal val EXTENSIONS_STATE =
    ExtensionsUiState(
        isLoading = false,
        sections =
            listOf(
                ExtensionSection.Updates(listOf(KOMGA, MANGA_DEX)),
                ExtensionSection.Installed(listOf(GONE, BATO, ROGUE), order = InstalledOrder.NAME),
                ExtensionSection.Available(lang = "en", items = listOf(ROYAL_ROAD, WEBTOONS)),
                ExtensionSection.Available(lang = "pt", items = listOf(UNION)),
            ),
        steps = mapOf(KOMGA.id to InstallStep.DOWNLOADING),
        isShowingKinds = true,
        availableLanguages = listOf("all", "en", "pt"),
        enabledLanguages = setOf("all", "en"),
    )
