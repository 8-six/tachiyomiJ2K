package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategoryUpdatesRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.isOn
import eu.kanade.tachiyomi.feature.settings.state.value

/** Settings > Downloads: how chapters are kept and removed; the folder and its usage are in Storage. */
@Composable
fun SettingsDownloadsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)
    val downloads = state.downloads
    val library = state.library

    // The category rows list the categories, which can change in Edit categories while this page is away.
    LifecycleResumeEffect(onEvent) {
        onEvent(SettingsEvent.CategoriesRequested)

        onPauseOrDispose {}
    }

    SettingsScaffold(titleRes = R.string.downloads, onBack = onBack, modifier = modifier) { padding ->
        TachiCardGroups(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
        ) {
            DownloadFormatRows(downloads = downloads, onEvent = onEvent, marks = marks)
            RemoveSection(downloads = downloads, library = library, onEvent = onEvent, marks = marks)
            DownloadNewSection(downloads = downloads, library = library, onEvent = onEvent, marks = marks)
            DownloadAheadSection(downloads = downloads, onEvent = onEvent, marks = marks)
            AutomaticRemovalSection(downloads = downloads, onEvent = onEvent, marks = marks)
        }
    }
}

@Composable
private fun AutomaticRemovalSection(
    downloads: SettingsDownloadState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.automatic_removal)
    ChoiceRow(
        row = SettingsDownloadChoice.DELETE_REMOVED,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
}

@Composable
private fun RemoveSection(
    downloads: SettingsDownloadState,
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.remove_after_read)
    DownloadToggleRow(
        toggle = SettingsDownloadToggle.REMOVE_WHEN_MARKED_READ,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
    ChoiceRow(
        row = SettingsDownloadChoice.REMOVE_AFTER_READ,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )

    // J2K lists the excluded categories only while chapters are removed after reading.
    if (downloads.value(SettingsDownloadChoice.REMOVE_AFTER_READ) != NEVER_REMOVE) {
        val resources = LocalResources.current

        SettingsMultiChoiceRow(
            item = SettingsDownloadItems.removeExcludedCategories,
            choice = downloads.removeExcludedChoice(resources = resources, library = library),
            onConfirm = { indices ->
                val ids = library.categoryOptions(resources).map { (id, _) -> id }

                onEvent(SettingsEvent.RemoveExcludedCategoriesChanged(ids.valuesAt(indices)))
            },
            marks = marks,
        )
    }

    DownloadToggleRow(
        toggle = SettingsDownloadToggle.REMOVE_BOOKMARKED,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
}

@Composable
private fun DownloadNewSection(
    downloads: SettingsDownloadState,
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.download_new_chapters)
    DownloadToggleRow(
        toggle = SettingsDownloadToggle.DOWNLOAD_NEW,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )

    if (downloads.isOn(SettingsDownloadToggle.DOWNLOAD_NEW)) {
        SettingsCategoryUpdatesRow(
            item = SettingsDownloadItems.downloadNewCategories,
            updates = downloads.newChapterCategories(resources = LocalResources.current, library = library),
            onConfirm = { included, excluded ->
                onEvent(SettingsEvent.DownloadNewCategoriesChanged(included = included, excluded = excluded))
            },
            marks = marks,
        )
    }
}

@Composable
private fun DownloadAheadSection(
    downloads: SettingsDownloadState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.download_ahead)
    ChoiceRow(
        row = SettingsDownloadChoice.DOWNLOAD_AHEAD,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
    SettingsInfoText(textRes = R.string.download_ahead_info)
}

@Composable
internal fun DownloadToggleRow(
    toggle: SettingsDownloadToggle,
    downloads: SettingsDownloadState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsSwitchRow(
        item = toggle.item,
        checked = downloads.isOn(toggle),
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.DownloadToggleChanged(toggle, isEnabled)) },
        marks = marks,
    )
}

@Composable
private fun ChoiceRow(
    row: SettingsDownloadChoice,
    downloads: SettingsDownloadState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = row.item,
        choice = downloads.choice(row = row, resources = LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.DownloadChoiceChanged(row, row.values[index])) },
        marks = marks,
    )
}

private const val NEVER_REMOVE = -1

@Preview
@Composable
private fun SettingsDownloadsPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsDownloadsContent(
            state =
                SettingsUiState(
                    downloads =
                        SettingsDownloadState(toggles = mapOf(SettingsDownloadToggle.DOWNLOAD_NEW to true)),
                    library =
                        SettingsLibraryState(categories = listOf(SettingsLibraryCategory(id = 1, name = "Reading"))),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
