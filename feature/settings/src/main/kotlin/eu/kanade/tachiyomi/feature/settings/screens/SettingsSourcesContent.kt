package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsTabRow
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_SHIZUKU
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsSourceCategories
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

private val TAB_TITLES = SettingsSourcesTab.entries.map { tab -> tab.titleRes }

/**
 * Settings > Sources and downloads: where works come from, and how their chapters are kept. [initialTab] is the tab the
 * page opens on: by default the one holding the row a search opened.
 */
@Suppress("LongParameterList") // The page's two optional entry points: a search hit and a starting tab.
@Composable
fun SettingsSourcesContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
    initialTab: SettingsSourcesTab = SettingsSourcesTab.holding(highlightKey),
    sourceCategories: SettingsSourceCategories = SettingsSourceCategories(),
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)
    val snackbars = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableStateOf(initialTab) }

    MigrationSourcesUndoEffect(undo = state.browse.migrationSourcesUndo, snackbars = snackbars, onEvent = onEvent)

    SettingsScaffold(
        titleRes = R.string.settings_sources,
        onBack = onBack,
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbars) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SettingsTabRow(
                titles = TAB_TITLES,
                selected = tab.ordinal,
                onSelect = { index -> tab = SettingsSourcesTab.entries[index] },
            )

            when (tab) {
                SettingsSourcesTab.SOURCES -> {
                    SettingsBrowsePage(
                        state = state,
                        onEvent = onEvent,
                        marks = marks,
                        modifier = Modifier.weight(1f),
                        sourceCategories = sourceCategories,
                    )
                }

                SettingsSourcesTab.DOWNLOADS -> {
                    SettingsDownloadsPage(
                        state = state,
                        onEvent = onEvent,
                        marks = marks,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun SettingsSourcesPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsSourcesContent(
            state = SettingsUiState(extensionInstaller = EXTENSION_INSTALLER_SHIZUKU, isBelowAndroid12 = true),
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun SettingsDownloadsPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsSourcesContent(
            state =
                SettingsUiState(
                    downloads =
                        SettingsDownloadState(toggles = mapOf(SettingsDownloadToggle.DOWNLOAD_NEW to true)),
                    library =
                        SettingsLibraryState(categories = listOf(SettingsLibraryCategory(id = 1, name = "Reading"))),
                ),
            onEvent = {},
            onBack = {},
            initialTab = SettingsSourcesTab.DOWNLOADS,
        )
    }
}
