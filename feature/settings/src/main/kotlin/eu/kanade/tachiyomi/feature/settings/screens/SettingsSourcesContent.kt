package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.tachiPageScroll
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_SHIZUKU
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsSourceCategories
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

/** Settings > Sources: extensions, what the global search reads and how works migrate. */
@Suppress("LongParameterList") // The categories come from their own store, beside the page's usual parameters.
@Composable
fun SettingsSourcesContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
    sourceCategories: SettingsSourceCategories = SettingsSourceCategories(),
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)
    val snackbars = remember { SnackbarHostState() }

    MigrationSourcesUndoEffect(undo = state.browse.migrationSourcesUndo, snackbars = snackbars, onEvent = onEvent)

    SettingsScaffold(
        titleRes = R.string.settings_sources,
        onBack = onBack,
        modifier = modifier,
        snackbarHost = { TachiSnackbarHost(snackbars) },
    ) { padding ->
        SettingsBrowsePage(
            state = state,
            onEvent = onEvent,
            marks = marks,
            modifier = Modifier.tachiPageScroll(padding),
            sourceCategories = sourceCategories,
        )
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
