package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The rows of Settings > Browse beside the extension installer, in J2K's page order. */
object SettingsBrowseItems {
    val hideInLibrary = item("browse_hide_in_library_items", R.string.hide_in_library_items)

    val showDuplicates =
        item(
            key = "browse_show_duplicate_in_library_items",
            titleRes = R.string.show_duplicate_in_library_items,
            summaryRes = R.string.show_duplicate_in_library_items_summary,
        )

    val checkExtensionUpdates =
        item(
            key = PreferenceKeys.AUTOMATIC_EXT_UPDATES,
            titleRes = R.string.check_for_extension_updates,
            categoryRes = R.string.settings_extensions,
        )

    val autoUpdateExtensions =
        item(
            key = PreferenceKeys.AUTO_UPDATE_EXTENSIONS,
            titleRes = R.string.auto_update_extensions,
            categoryRes = R.string.settings_extensions,
        )

    // J2K's key for the row that opens the extension stores page.
    val extensionRepos =
        item(
            key = "pref_edit_extension_repos",
            titleRes = R.string.extension_repos,
            categoryRes = R.string.settings_extensions,
        )

    val revokeTrust =
        item(
            key = "ext_revoke_trust",
            titleRes = R.string.ext_revoke_trust,
            categoryRes = R.string.settings_extensions,
        )

    val onlySearchPinned =
        item(
            key = PreferenceKeys.ONLY_SEARCH_PINNED,
            titleRes = R.string.sources_to_search,
            categoryRes = R.string.label_global_search,
        )

    val showMangaSuggestions =
        item(
            key = "manga_suggestions",
            titleRes = R.string.show_manga_suggestions,
            categoryRes = R.string.suggestions,
        )

    val mangaSuggestionsSource =
        item(
            key = "manga_suggestions_source",
            titleRes = R.string.manga_suggestions_source,
            categoryRes = R.string.suggestions,
        )

    val precacheCoverChoices =
        item(
            key = "precache_cover_choices",
            titleRes = R.string.precache_cover_choices,
            categoryRes = R.string.suggestions,
        )

    val showRelatedManga =
        item(
            key = "manga_relations",
            titleRes = R.string.show_related_manga,
            summaryRes = R.string.show_related_manga_summary,
            categoryRes = R.string.suggestions,
        )

    val showSearchHistory =
        item(
            key = PreferenceKeys.SHOW_BROWSE_SEARCH_HISTORY,
            titleRes = R.string.show_recent_searches,
            categoryRes = R.string.search_history,
        )

    // J2K's key for the row that clears the recent searches of Browse.
    val clearSearchHistory =
        item(
            key = "pref_clear_search_history",
            titleRes = R.string.clear_history,
            categoryRes = R.string.search_history,
        )

    val sourceMigration =
        item(
            key = "source_migration",
            titleRes = R.string.source_migration,
            categoryRes = R.string.migration,
        )

    val skipPreMigration =
        item(
            key = PreferenceKeys.SKIP_PRE_MIGRATION,
            titleRes = R.string.skip_pre_migration,
            summaryRes = R.string.use_last_saved_migration_preferences,
            categoryRes = R.string.migration,
        )

    val matchPinnedSources =
        item(
            key = "match_pinned_sources",
            titleRes = R.string.match_pinned_sources,
            summaryRes = R.string.only_enable_pinned_for_migration,
            categoryRes = R.string.migration,
        )

    val matchEnabledSources =
        item(
            key = "match_enabled_sources",
            titleRes = R.string.match_enabled_sources,
            summaryRes = R.string.only_enable_enabled_for_migration,
            categoryRes = R.string.migration,
        )

    val showNsfw =
        item(
            key = PreferenceKeys.SHOW_NSFW_SOURCE,
            titleRes = R.string.show_in_sources_and_extensions,
            summaryRes = R.string.requires_app_restart,
            categoryRes = R.string.nsfw_sources,
        )

    private fun item(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
        @StringRes categoryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.BROWSE,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
    )
}
