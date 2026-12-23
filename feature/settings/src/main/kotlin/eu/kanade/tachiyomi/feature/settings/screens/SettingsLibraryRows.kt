package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategoryUpdatesRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoiceRow
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState

@Composable
internal fun DefaultCategoryRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = SettingsItems.defaultCategory,
        choice = library.defaultCategoryChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.DefaultCategoryChanged(library.defaultCategoryValues[index])) },
        marks = marks,
    )
}

@Composable
internal fun MarkDuplicateReadRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsMultiChoiceRow(
        item = SettingsItems.markDuplicateRead,
        choice = library.markDuplicateReadChoice(LocalResources.current),
        onConfirm = { indices -> onEvent(SettingsEvent.MarkDuplicateReadChanged(DUPLICATE_READ.valuesAt(indices))) },
        marks = marks,
    )
}

@Composable
internal fun DeviceRestrictionsRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsMultiChoiceRow(
        item = SettingsItems.updateDeviceRestrictions,
        choice = library.deviceRestrictionsChoice(LocalResources.current),
        onConfirm = { indices ->
            onEvent(SettingsEvent.UpdateDeviceRestrictionsChanged(DEVICE_RESTRICTIONS.valuesAt(indices)))
        },
        marks = marks,
    )
}

@Composable
internal fun EntryRestrictionsRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsMultiChoiceRow(
        item = SettingsItems.updateEntryRestrictions,
        choice = library.entryRestrictionsChoice(LocalResources.current),
        onConfirm = { indices ->
            onEvent(SettingsEvent.UpdateEntryRestrictionsChanged(ENTRY_RESTRICTIONS.valuesAt(indices)))
        },
        marks = marks,
    )
}

@Composable
internal fun UpdateCategoriesRow(
    library: SettingsLibraryState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategoryUpdatesRow(
        item = SettingsItems.updateCategories,
        updates = library.updateCategories(LocalResources.current),
        onConfirm = { included, excluded -> onEvent(SettingsEvent.UpdateCategoriesChanged(included, excluded)) },
        marks = marks,
    )
}
