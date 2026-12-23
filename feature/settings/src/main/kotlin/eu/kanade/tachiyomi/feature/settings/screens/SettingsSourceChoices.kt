package eu.kanade.tachiyomi.feature.settings.screens

import android.content.res.Resources
import androidx.annotation.PluralsRes
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategoryUpdates
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsMultiChoice
import eu.kanade.tachiyomi.feature.settings.state.AUTO_UPDATE_EXTENSIONS_WIFI
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_PACKAGE_INSTALLER
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_PRIVATE
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_SHIZUKU
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.isOn
import eu.kanade.tachiyomi.feature.settings.state.value

// The list rows of Settings > Sources and downloads and the suggestions, for the pages and for the settings search.

private val DEFAULTS = SettingsUiState()
internal val INSTALLER_VALUES =
    listOf(EXTENSION_INSTALLER_PACKAGE_INSTALLER, EXTENSION_INSTALLER_SHIZUKU, EXTENSION_INSTALLER_PRIVATE)

private val AUTO_UPDATE_LABELS =
    listOf(R.string.over_any_network, R.string.over_wifi_only, R.string.dont_auto_update)

internal fun SettingsUiState.installerChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options =
            listOf(R.string.ext_installer_default, R.string.ext_installer_shizuku, R.string.ext_installer_private)
                .map(resources::getString),
        selectedIndex = INSTALLER_VALUES.indexOf(extensionInstaller).coerceAtLeast(0),
        defaultIndex = INSTALLER_VALUES.indexOf(DEFAULTS.extensionInstaller).coerceAtLeast(0),
    )

internal fun SettingsUiState.autoUpdateExtensionsChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = AUTO_UPDATE_LABELS.map(resources::getString),
        selectedIndex = browse.autoUpdateExtensions.coerceIn(AUTO_UPDATE_LABELS.indices),
        defaultIndex = AUTO_UPDATE_EXTENSIONS_WIFI,
    )

internal fun SettingsUiState.sourcesToSearchChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = listOf(R.string.all_enabled, R.string.pinned_only).map(resources::getString),
        selectedIndex = if (browse.isOn(SettingsBrowseToggle.ONLY_SEARCH_PINNED)) 1 else 0,
        defaultIndex = 0,
    )

internal fun SettingsUiState.extensionStoresSummary(resources: Resources): String? =
    extensionStoreCount
        .takeIf { count -> count > 0 }
        ?.let { count -> resources.getQuantityString(R.plurals.extension_store_count, count, count) }

internal fun SettingsUiState.suggestionChoice(
    choice: SettingsBrowseChoice,
    resources: Resources,
): SettingsChoice {
    val labels =
        when (choice) {
            SettingsBrowseChoice.MANGA_SUGGESTIONS, SettingsBrowseChoice.PRECACHE_COVER_CHOICES -> {
                listOf(R.string.never, R.string.over_wifi_only, R.string.always)
            }

            SettingsBrowseChoice.MANGA_SUGGESTIONS_SOURCE -> {
                listOf(R.string.manga_suggestions_from_source, R.string.manga_suggestions_from_trackers)
            }
        }

    return SettingsChoice(
        options = labels.map(resources::getString),
        selectedIndex = browse.value(choice).coerceIn(labels.indices),
        defaultIndex = choice.default,
    )
}

/** The labels of a Downloads row, in the order of its values; the two concurrency rows are sliders. */
internal fun SettingsDownloadState.choice(
    row: SettingsDownloadChoice,
    resources: Resources,
): SettingsChoice =
    SettingsChoice(
        options =
            when (row) {
                SettingsDownloadChoice.CONCURRENT_SOURCES, SettingsDownloadChoice.CONCURRENT_PAGES -> {
                    row.values.map { count -> resources.getQuantityString(row.countLabelRes, count, count) }
                }

                SettingsDownloadChoice.REMOVE_AFTER_READ -> {
                    listOf(
                        R.string.never,
                        R.string.last_read_chapter,
                        R.string.second_to_last,
                        R.string.third_to_last,
                        R.string.fourth_to_last,
                        R.string.fifth_to_last,
                    ).map(resources::getString)
                }

                SettingsDownloadChoice.DOWNLOAD_AHEAD -> {
                    row.values.map { count ->
                        if (count == 0) {
                            resources.getString(R.string.never)
                        } else {
                            resources.getQuantityString(R.plurals.next_unread_chapters, count, count)
                        }
                    }
                }

                SettingsDownloadChoice.DELETE_REMOVED -> {
                    listOf(R.string.ask_on_chapters_page, R.string.always_keep, R.string.always_delete)
                        .map(resources::getString)
                }
            },
        // A value J2K never offers falls back to the first entry, as its list summary does.
        selectedIndex = row.values.indexOf(value(row)).coerceAtLeast(0),
        defaultIndex = row.values.indexOf(row.default),
    )

/** Names the count a concurrency slider shows. */
@get:PluralsRes
internal val SettingsDownloadChoice.countLabelRes: Int
    get() = if (this == SettingsDownloadChoice.CONCURRENT_SOURCES) R.plurals.num_sources else R.plurals.num_pages

internal fun SettingsDownloadState.removeExcludedChoice(
    resources: Resources,
    library: SettingsLibraryState,
): SettingsMultiChoice {
    val options = library.categoryOptions(resources)

    return SettingsMultiChoice(
        options = options.map { (_, name) -> name },
        selectedIndices =
            options.indices.filterTo(mutableSetOf()) { index -> options[index].first in removeExcludedCategories },
        defaultIndices = emptySet(),
        noneLabel = resources.getString(R.string.none),
    )
}

internal fun SettingsDownloadState.newChapterCategories(
    resources: Resources,
    library: SettingsLibraryState,
): SettingsCategoryUpdates =
    SettingsCategoryUpdates(
        categories = library.categoryOptions(resources),
        included = downloadNewCategories,
        excluded = downloadNewCategoriesExcluded,
    )
