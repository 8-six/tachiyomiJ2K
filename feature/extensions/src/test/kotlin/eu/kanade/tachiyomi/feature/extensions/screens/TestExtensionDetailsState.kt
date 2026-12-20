package eu.kanade.tachiyomi.feature.extensions.screens

import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.details
import eu.kanade.tachiyomi.feature.extensions.state.extension
import eu.kanade.tachiyomi.feature.extensions.state.source

private val MANGA_DEX = extension(name = "MangaDex", state = ExtensionState.HAS_UPDATE, lang = "all", isNsfw = true)

internal val DETAILS_STATE =
    ExtensionDetailsUiState(
        isLoading = false,
        details =
            details(
                info = MANGA_DEX,
                sources =
                    listOf(
                        source(id = 1L, name = "MangaDex", lang = "en", isConfigurable = true),
                        source(id = 2L, name = "MangaDex", lang = "pt-BR", isEnabled = false, isConfigurable = true),
                        source(id = 3L, name = "MangaDex", lang = "ja"),
                    ),
                repoUrl = "https://github.com/keiyoushi/extensions",
            ),
    )

internal val OBSOLETE_STATE =
    ExtensionDetailsUiState(
        isLoading = false,
        details =
            details(
                info = extension("Old Reader", ExtensionState.OBSOLETE, lang = "pt"),
                isShared = false,
                sources = listOf(source(id = 4L, name = "Old Reader", lang = "pt")),
            ),
    )

internal val UNTRUSTED_STATE =
    ExtensionDetailsUiState(
        isLoading = false,
        details = details(info = extension("Rogue Scans", ExtensionState.UNTRUSTED), sources = emptyList()),
    )
