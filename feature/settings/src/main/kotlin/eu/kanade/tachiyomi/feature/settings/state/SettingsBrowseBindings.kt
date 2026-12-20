package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** The preferences of the Browse page beside the installer, which [SettingsPreferenceBindings] binds itself. */
internal class SettingsBrowseBindings(
    preferences: Preferences,
) {
    private val toggles: Map<SettingsBrowseToggle, Preference<Boolean>> =
        with(preferences) {
            mapOf(
                SettingsBrowseToggle.HIDE_IN_LIBRARY to hideInLibraryItems(),
                SettingsBrowseToggle.SHOW_DUPLICATES to showDuplicateInLibraryItems(),
                SettingsBrowseToggle.CHECK_EXTENSION_UPDATES to automaticExtUpdates(),
                SettingsBrowseToggle.ONLY_SEARCH_PINNED to onlySearchPinned(),
                SettingsBrowseToggle.SHOW_RELATED_MANGA to mangaRelations(),
                SettingsBrowseToggle.SHOW_SEARCH_HISTORY to showBrowseSearchHistory(),
                SettingsBrowseToggle.SKIP_PRE_MIGRATION to skipPreMigration(),
                SettingsBrowseToggle.SHOW_NSFW to showNsfwSources(),
            )
        }

    private val choices: Map<SettingsBrowseChoice, Preference<Int>> =
        with(preferences) {
            mapOf(
                SettingsBrowseChoice.MANGA_SUGGESTIONS to mangaSuggestions(),
                SettingsBrowseChoice.MANGA_SUGGESTIONS_SOURCE to mangaSuggestionsSource(),
                SettingsBrowseChoice.PRECACHE_COVER_CHOICES to precacheCoverChoices(),
            )
        }

    private val autoUpdate = preferences.autoUpdateExtensions()
    private val searchHistory = preferences.browseSearchHistory()
    private val migrationSources = preferences.migrationSources()
    private val pinnedCatalogues = preferences.pinnedCatalogues()
    private val enabledLanguages = preferences.enabledLanguages()
    private val hiddenSources = preferences.hiddenSources()

    val bound: List<Preference<*>> = toggles.values + choices.values + autoUpdate

    /**
     * The history has no row of its own to restore, but its clear row shows only while it holds searches.
     * The migration sources are written by the match rows and keep the skip row visible once set.
     */
    val watched: List<Preference<*>> = listOf(searchHistory, migrationSources)

    fun load(): SettingsBrowseState =
        SettingsBrowseState(
            toggles = toggles.mapValues { (_, preference) -> preference.get() },
            choices = choices.mapValues { (_, preference) -> preference.get() },
            autoUpdateExtensions = autoUpdate.get(),
            hasSearchHistory = hasStoredSearches(searchHistory.get()),
            hasSavedMigrationSources = migrationSources.isSet(),
        )

    fun storedMigrationSources(): String = migrationSources.get()

    fun pinnedMigrationSources(): String = pinnedCatalogues.get().joinToString("/")

    /** J2K sorts by the "language and name" label it shows in the migration source picker, then stores ids. */
    fun enabledMigrationSources(sources: List<SettingsCatalogueSource>): String {
        val languages = enabledLanguages.get()
        val hidden = hiddenSources.get()

        return sources
            .asSequence()
            .filter { source -> source.language in languages }
            .filterNot { source -> source.id.toString() in hidden }
            .sortedBy { source -> "(${source.language}) ${source.name}" }
            .joinToString("/") { source -> source.id.toString() }
    }

    fun persist(event: SettingsEvent.BrowseRow) {
        when (event) {
            is SettingsEvent.BrowseToggleChanged -> toggles.getValue(event.toggle).set(event.isEnabled)
            is SettingsEvent.AutoUpdateExtensionsChanged -> autoUpdate.set(event.value)
            is SettingsEvent.BrowseChoiceChanged -> choices.getValue(event.choice).set(event.value)
            SettingsEvent.SearchHistoryCleared -> searchHistory.delete()
            is SettingsEvent.MigrationSourcesMatched -> migrationSources.set(event.sources)
            is SettingsEvent.MigrationSourcesUndo -> migrationSources.set(event.previous)
            SettingsEvent.MatchPinnedSourcesRequested -> Unit
            SettingsEvent.MatchEnabledSourcesRequested -> Unit
            is SettingsEvent.MigrationSourcesNoticeDismissed -> Unit
        }
    }
}

/** The history is stored as a JSON list, `[]` once it is empty. */
internal fun hasStoredSearches(stored: String): Boolean = stored.isNotBlank() && stored.trim() != "[]"
