package eu.kanade.tachiyomi.feature.extensions.screens

import eu.kanade.tachiyomi.feature.extensions.state.ExtensionChoices
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.TestRepos
import eu.kanade.tachiyomi.feature.extensions.state.extension
import eu.kanade.tachiyomi.feature.extensions.state.source

internal val ILHA_SOURCE = source(id = 21L, name = "Ilha Scans", lang = "pt-BR", baseUrl = "https://ilha.example")
internal val ILHA =
    extension(name = "Ilha Scans", state = ExtensionState.HAS_UPDATE, lang = "pt-BR", sources = listOf(ILHA_SOURCE))
        .copy(repoUrl = TestRepos.keiyoushi.url)
internal val NORTE =
    extension(
        name = "Estação Norte",
        state = ExtensionState.INSTALLED,
        lang = "all",
        sources =
            listOf("en", "pt-BR", "es", "fr").mapIndexed { index, lang ->
                source(
                    id = 31L + index,
                    name = "Estação Norte",
                    lang = lang,
                    isConfigurable = true,
                    baseUrl = "https://norte.example",
                )
            },
    ).copy(repoUrl = TestRepos.keiyoushi.url)
internal val EXPIRED =
    extension(
        name = "Old Reader",
        state = ExtensionState.OBSOLETE,
        lang = "pt",
        sources = listOf(source(id = 41L, name = "Old Reader")),
    )

/** The details of [ILHA] open. */
internal val SHEET_STATE: ExtensionsUiState =
    EXTENSIONS_STATE.copy(
        groups = ExtensionGroups(untrusted = listOf(ROGUE), installed = listOf(ILHA, NORTE, EXPIRED)),
        choices = ExtensionChoices(hiddenSources = setOf("34"), pinnedSources = setOf("21")),
        works = mapOf(21L to 31, 31L to 1),
        openId = ILHA.id,
    )
