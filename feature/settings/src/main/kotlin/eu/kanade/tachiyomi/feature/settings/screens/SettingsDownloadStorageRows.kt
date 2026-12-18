package eu.kanade.tachiyomi.feature.settings.screens

import android.text.format.Formatter
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsSliderRow
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.value

/** The rows above J2K's first group on Settings > Downloads: the folder, its usage, the format and the concurrency. */
@Composable
internal fun DownloadStorageRows(
    downloads: SettingsDownloadState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsActionRow(
        item = SettingsDownloadItems.location,
        onClick = { onEvent(SettingsEvent.DownloadLocationRequested) },
        marks = marks,
        summary = downloads.location,
    )
    SettingsActionRow(
        item = SettingsDownloadItems.storageUsage,
        onClick = { onEvent(SettingsEvent.StorageUsageRequested) },
        marks = marks,
        summary = storageUsageSummary(downloads.usedBytes),
    )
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

// J2K's summary until the folder is sized, then the total the storage page shows.
@Composable
@ReadOnlyComposable
private fun storageUsageSummary(usedBytes: Long?): String =
    if (usedBytes == null) {
        stringResource(R.string.storage_usage_summary)
    } else {
        stringResource(R.string.storage_usage_total, Formatter.formatShortFileSize(LocalContext.current, usedBytes))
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
