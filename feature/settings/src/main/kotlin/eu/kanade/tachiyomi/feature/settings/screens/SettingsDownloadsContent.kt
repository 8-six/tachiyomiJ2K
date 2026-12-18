package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategoryUpdates
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategoryUpdatesRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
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

/** J2K's Settings > Downloads, without the storage usage and concurrency rows (see the download storage page). */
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

    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.downloads, onBack = onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingsActionRow(
                item = SettingsDownloadItems.location,
                onClick = { onEvent(SettingsEvent.DownloadLocationRequested) },
                marks = marks,
                summary = downloads.location,
            )
            ToggleRow(
                toggle = SettingsDownloadToggle.ONLY_OVER_WIFI,
                downloads = downloads,
                onEvent = onEvent,
                marks = marks,
            )
            ToggleRow(
                toggle = SettingsDownloadToggle.SAVE_AS_CBZ,
                downloads = downloads,
                onEvent = onEvent,
                marks = marks,
            )
            ToggleRow(
                toggle = SettingsDownloadToggle.SPLIT_TALL_IMAGES,
                downloads = downloads,
                onEvent = onEvent,
                marks = marks,
            )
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
        choice =
            downloadChoice(
                choice = SettingsDownloadChoice.DELETE_REMOVED,
                labels =
                    listOf(
                        stringResource(R.string.ask_on_chapters_page),
                        stringResource(R.string.always_keep),
                        stringResource(R.string.always_delete),
                    ),
                downloads = downloads,
            ),
        row = SettingsDownloadChoice.DELETE_REMOVED,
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
    ToggleRow(
        toggle = SettingsDownloadToggle.REMOVE_WHEN_MARKED_READ,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
    ChoiceRow(
        choice =
            downloadChoice(
                choice = SettingsDownloadChoice.REMOVE_AFTER_READ,
                labels =
                    listOf(
                        R.string.never,
                        R.string.last_read_chapter,
                        R.string.second_to_last,
                        R.string.third_to_last,
                        R.string.fourth_to_last,
                        R.string.fifth_to_last,
                    ).map { label -> stringResource(label) },
                downloads = downloads,
            ),
        row = SettingsDownloadChoice.REMOVE_AFTER_READ,
        onEvent = onEvent,
        marks = marks,
    )

    // J2K lists the excluded categories only while chapters are removed after reading.
    if (downloads.value(SettingsDownloadChoice.REMOVE_AFTER_READ) != NEVER_REMOVE) {
        val options = categoryOptions(library)

        SettingsMultiChoiceRow(
            item = SettingsDownloadItems.removeExcludedCategories,
            choice =
                SettingsMultiChoice(
                    options = options.map { (_, name) -> name },
                    selectedIndices =
                        options.indices.filterTo(mutableSetOf()) { index ->
                            options[index].first in downloads.removeExcludedCategories
                        },
                    defaultIndices = emptySet(),
                    noneLabel = stringResource(R.string.none),
                ),
            onConfirm = { indices ->
                onEvent(
                    SettingsEvent.RemoveExcludedCategoriesChanged(indices.mapTo(mutableSetOf()) { options[it].first }),
                )
            },
            marks = marks,
        )
    }

    ToggleRow(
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
    ToggleRow(toggle = SettingsDownloadToggle.DOWNLOAD_NEW, downloads = downloads, onEvent = onEvent, marks = marks)

    if (downloads.isOn(SettingsDownloadToggle.DOWNLOAD_NEW)) {
        SettingsCategoryUpdatesRow(
            item = SettingsDownloadItems.downloadNewCategories,
            updates =
                SettingsCategoryUpdates(
                    categories = categoryOptions(library),
                    included = downloads.downloadNewCategories,
                    excluded = downloads.downloadNewCategoriesExcluded,
                ),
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
    val counts = SettingsDownloadChoice.DOWNLOAD_AHEAD.values.drop(1)

    SettingsCategory(titleRes = R.string.download_ahead)
    ChoiceRow(
        choice =
            downloadChoice(
                choice = SettingsDownloadChoice.DOWNLOAD_AHEAD,
                labels =
                    listOf(stringResource(R.string.never)) +
                        counts.map { count -> pluralStringResource(R.plurals.next_unread_chapters, count, count) },
                downloads = downloads,
            ),
        row = SettingsDownloadChoice.DOWNLOAD_AHEAD,
        onEvent = onEvent,
        marks = marks,
    )
    SettingsInfoText(textRes = R.string.download_ahead_info)
}

@Composable
private fun ToggleRow(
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
    choice: SettingsChoice,
    row: SettingsDownloadChoice,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = row.item,
        choice = choice,
        onSelect = { index -> onEvent(SettingsEvent.DownloadChoiceChanged(row, row.values[index])) },
        marks = marks,
    )
}

// A plain function, not a composable: the label list would make a composable's parameters unstable.
private fun downloadChoice(
    choice: SettingsDownloadChoice,
    labels: List<String>,
    downloads: SettingsDownloadState,
) = SettingsChoice(
    options = labels,
    // A value J2K never offers falls back to the first entry, as its list summary does.
    selectedIndex = choice.values.indexOf(downloads.value(choice)).coerceAtLeast(0),
    defaultIndex = choice.values.indexOf(choice.default),
)

private const val NEVER_REMOVE = -1

@Preview
@Composable
private fun SettingsDownloadsPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsDownloadsContent(
            state =
                SettingsUiState(
                    downloads =
                        SettingsDownloadState(
                            toggles = mapOf(SettingsDownloadToggle.DOWNLOAD_NEW to true),
                            location = "primary:TachiyomiJ2K/downloads",
                        ),
                    library =
                        SettingsLibraryState(categories = listOf(SettingsLibraryCategory(id = 1, name = "Reading"))),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
