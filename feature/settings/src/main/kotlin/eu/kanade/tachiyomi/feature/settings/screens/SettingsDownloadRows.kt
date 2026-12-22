package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsSliderRow
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.value

/** The rows above J2K's first group of downloads: the network, the format and the concurrency. */
@Composable
internal fun DownloadFormatRows(
    downloads: SettingsDownloadState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    DownloadToggleRow(
        toggle = SettingsDownloadToggle.ONLY_OVER_WIFI,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
    DownloadToggleRow(
        toggle = SettingsDownloadToggle.SAVE_AS_CBZ,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
    DownloadToggleRow(
        toggle = SettingsDownloadToggle.SPLIT_TALL_IMAGES,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
    SliderRow(
        choice = SettingsDownloadChoice.CONCURRENT_SOURCES,
        labelRes = R.plurals.num_sources,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
    SliderRow(
        choice = SettingsDownloadChoice.CONCURRENT_PAGES,
        labelRes = R.plurals.num_pages,
        downloads = downloads,
        onEvent = onEvent,
        marks = marks,
    )
}

@Composable
private fun SliderRow(
    choice: SettingsDownloadChoice,
    @PluralsRes labelRes: Int,
    downloads: SettingsDownloadState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsSliderRow(
        item = choice.item,
        value = downloads.value(choice),
        range = choice.values.first()..choice.values.last(),
        defaultValue = choice.default,
        labelRes = labelRes,
        onValueChange = { value -> onEvent(SettingsEvent.DownloadChoiceChanged(choice, value)) },
        marks = marks,
    )
}
