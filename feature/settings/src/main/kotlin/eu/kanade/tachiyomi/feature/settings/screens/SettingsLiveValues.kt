package eu.kanade.tachiyomi.feature.settings.screens

import android.content.Context
import android.content.res.Resources
import android.text.format.Formatter
import eu.kanade.tachiyomi.core.designsystem.theme.toHex
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategoryUpdates
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoice
import eu.kanade.tachiyomi.feature.settings.components.label
import eu.kanade.tachiyomi.feature.settings.components.names
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsAppUpdateItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLiveTexts
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelColor
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelState
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderSet
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderState
import eu.kanade.tachiyomi.feature.settings.state.SettingsRecentsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsSecurityItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsStorageItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.value
import eu.kanade.tachiyomi.feature.settings.state.values

/**
 * What each row shows as its value right now, so that search finds a row by it as J2K does. A row without a value,
 * such as a switch, is left out, and so is the webhook address, which can hold a secret.
 */
internal fun settingsLiveTexts(
    context: Context,
    resources: Resources,
    state: SettingsUiState,
    advanced: SettingsAdvancedUiState,
): SettingsLiveTexts {
    val values =
        appearanceValues(resources, state) +
            libraryValues(resources, state) +
            state.reader.liveValues(resources) +
            state.novel.liveValues(resources) +
            sourceValues(resources, state) +
            state.backup.liveValues(resources) +
            storageValues(context = context, resources = resources, state = state, advanced = advanced) +
            appValues(resources = resources, state = state, advanced = advanced)

    return SettingsLiveTexts(
        values = values.filterValues(String::isNotBlank),
        titles = mapOf(SettingsItems.editCategories.key to state.library.editCategoriesTitle(resources)),
    )
}

private fun appearanceValues(
    resources: Resources,
    state: SettingsUiState,
): Map<String, String> =
    mapOf(
        SettingsItems.colorTheme.key to state.themeNames(resources),
        SettingsItems.nightMode.key to state.nightModeChoice(resources).selectedLabel,
        SettingsItems.font.key to state.appFontChoice(resources).selectedLabel,
        SettingsItems.displayScale.key to resources.percent(state.displayScale),
        SettingsItems.animationSpeed.key to resources.percent(state.animationSpeed),
        SettingsItems.startingTab.key to state.startingTabChoice(resources).selectedLabel,
        SettingsItems.novelsTab.key to state.novelsTabChoice(resources).selectedLabel,
        SettingsItems.navLabels.key to state.navLabelsChoice(resources).selectedLabel,
        SettingsItems.sideNavMode.key to state.sideNavModeChoice(resources).selectedLabel,
        SettingsItems.sideNavIconAlignment.key to state.sideNavAlignmentChoice(resources).selectedLabel,
        SettingsItems.appLanguage.key to state.languageChoice(resources).selectedLabel,
        SettingsItems.dateFormat.key to state.dateFormatChoice(resources).selectedLabel,
        SettingsItems.contrast.key to state.contrastChoice(resources).selectedLabel,
        SettingsItems.paletteStyle.key to state.paletteChoice(resources).selectedLabel,
        SettingsItems.colorSpec.key to state.colorSpecChoice().selectedLabel,
        SettingsItems.corners.key to state.cornersChoice(resources).selectedLabel,
        SettingsItems.density.key to state.densityChoice(resources).selectedLabel,
    )

private fun libraryValues(
    resources: Resources,
    state: SettingsUiState,
): Map<String, String> {
    val library = state.library

    return mapOf(
        SettingsItems.editCategories.key to library.categoryCount(resources).orEmpty(),
        SettingsItems.defaultCategory.key to library.defaultCategoryChoice(resources).selectedLabel,
        SettingsItems.chapterNames.key to library.chapterNamesChoice(resources).selectedLabel,
        SettingsItems.autoReread.key to library.autoRereadChoice(resources).selectedLabel,
        SettingsItems.markDuplicateRead.key to library.markDuplicateReadChoice(resources).selectedLabels,
        SettingsItems.updateInterval.key to library.updateIntervalChoice(resources).selectedLabel,
        SettingsItems.updateDeviceRestrictions.key to library.deviceRestrictionsChoice(resources).selectedLabels,
        SettingsItems.updateEntryRestrictions.key to library.entryRestrictionsChoice(resources).selectedLabels,
        SettingsItems.updateCategories.key to library.updateCategories(resources).selectedLabels(resources),
    ) +
        SettingsBrowseChoice.entries.associate { choice ->
            choice.item.key to state.suggestionChoice(choice, resources).selectedLabel
        }
}

private fun SettingsReaderState.liveValues(resources: Resources): Map<String, String> =
    SettingsReaderChoice.entries.associate { choice ->
        val options = choice.options(resources)

        choice.item.key to options.choice(stored = value(choice), default = choice.default).selectedLabel
    } +
        SettingsReaderSet.entries.associate { set ->
            set.item.key to set.multiChoice(resources = resources, stored = values(set)).selectedLabels
        } +
        (SettingsReaderItems.lut.key to lutName.ifBlank { resources.getString(R.string.none) })

private fun SettingsNovelState.liveValues(resources: Resources): Map<String, String> {
    val paper = customPaper()

    return SettingsNovelChoice.entries.associate { choice ->
        val options = choice.options(resources)

        choice.item.key to options.choice(stored = value(choice), default = choice.default).selectedLabel
    } +
        mapOf(
            SettingsNovelItems.font.key to fontChoice(resources).selectedLabel,
            SettingsNovelItems.importedFonts.key to
                importedFontNames.ifEmpty { resources.getString(R.string.none) },
            SettingsNovelColor.BACKGROUND.item.key to paper.background.toHex(),
            SettingsNovelColor.TEXT.item.key to customTextLabel(resources),
        )
}

private fun sourceValues(
    resources: Resources,
    state: SettingsUiState,
): Map<String, String> {
    val downloads = state.downloads

    return mapOf(
        SettingsBrowseItems.extensionRepos.key to state.extensionStoresSummary(resources).orEmpty(),
        SettingsBrowseItems.autoUpdateExtensions.key to state.autoUpdateExtensionsChoice(resources).selectedLabel,
        SettingsItems.extensionInstaller.key to state.installerChoice(resources).selectedLabel,
        SettingsBrowseItems.onlySearchPinned.key to state.sourcesToSearchChoice(resources).selectedLabel,
        SettingsDownloadItems.removeExcludedCategories.key to
            downloads.removeExcludedChoice(resources = resources, library = state.library).selectedLabels,
        SettingsDownloadItems.downloadNewCategories.key to
            downloads.newChapterCategories(resources, state.library).selectedLabels(resources),
    ) +
        SettingsDownloadChoice.entries.associate { row ->
            row.item.key to downloads.choice(row, resources).selectedLabel
        }
}

private fun SettingsBackupState.liveValues(resources: Resources): Map<String, String> =
    SettingsBackupChoice.entries.associate { row -> row.item.key to choice(row, resources).selectedLabel } +
        (SettingsBackupItems.location.key to folder)

private fun storageValues(
    context: Context,
    resources: Resources,
    state: SettingsUiState,
    advanced: SettingsAdvancedUiState,
): Map<String, String> {
    val usage = state.downloads.usedBytes?.let { bytes -> Formatter.formatShortFileSize(context, bytes) }
    val cache = advanced.chapterCacheBytes?.let { bytes -> Formatter.formatFileSize(context, bytes) }

    return mapOf(
        SettingsStorageItems.downloadLocation.key to
            state.downloads.location.ifEmpty { resources.getString(R.string.download_location_app) },
        SettingsStorageItems.storageUsage.key to
            usage?.let { size -> resources.getString(R.string.storage_usage_total, size) }.orEmpty(),
        SettingsStorageItems.clearChapterCache.key to
            cache?.let { size -> resources.getString(R.string.used_, size) }.orEmpty(),
    )
}

private fun appValues(
    resources: Resources,
    state: SettingsUiState,
    advanced: SettingsAdvancedUiState,
): Map<String, String> =
    mapOf(
        SettingsRecentsItems.downloadButton.key to state.recentsDownloadsChoice(resources).selectedLabel,
        SettingsRecentsItems.historyGrouping.key to state.historyGroupingChoice(resources).selectedLabel,
        SettingsSecurityItems.lockAfter.key to state.lockAfterChoice(resources).selectedLabel,
        SettingsSecurityItems.secureScreen.key to state.secureScreenChoice(resources).selectedLabel,
        SettingsAppUpdateItems.autoUpdateApp.key to state.appUpdateChoice(resources).selectedLabel,
        SettingsAdvancedItems.doh.key to advanced.dohChoice(resources).selectedLabel,
        SettingsAdvancedItems.userAgent.key to advanced.userAgent,
    )

private val SettingsMultiChoice.selectedLabels: String
    get() = label(selectedIndices)

private fun SettingsCategoryUpdates.selectedLabels(resources: Resources): String =
    names(included).ifEmpty { listOf(resources.getString(R.string.all)) }.joinToString()

private fun Resources.percent(value: Int): String = getQuantityString(R.plurals.percent_value, value, value)
