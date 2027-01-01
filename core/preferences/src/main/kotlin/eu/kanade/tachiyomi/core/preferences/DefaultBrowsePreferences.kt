package eu.kanade.tachiyomi.core.preferences

import java.util.Locale

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
internal class DefaultBrowsePreferences(
    private val store: PreferenceStore,
) : BrowsePreferences {
    override fun browseAsList(): Preference<Boolean> = store.getBoolean(PreferenceKeys.CATALOGUE_AS_LIST, false)

    override fun sourceLayouts(): Preference<String> = store.getString(key = "source_layouts", defaultValue = "")

    override fun enabledLanguages(): Preference<Set<String>> =
        store.getStringSet(
            PreferenceKeys.ENABLED_LANGUAGES,
            setOfNotNull("all", "en", Locale.getDefault().language.takeIf { !it.startsWith("en") }),
        )

    override fun sourceSorting(): Preference<Int> = store.getInt(PreferenceKeys.SOURCES_SORT, 0)

    override fun anilistScoreType(): Preference<String> =
        store.getString(
            key = "anilist_score_type",
            defaultValue = "POINT_10",
        )

    override fun automaticExtUpdates(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.AUTOMATIC_EXT_UPDATES,
            true,
        )

    override fun extensionRepos(): Preference<Set<String>> = store.getStringSet("extension_repos", emptySet())

    override fun disabledExtensionRepos(): Preference<Set<String>> = store.getStringSet("disabled_repos", emptySet())

    override fun extensionRepoMetadata(): Preference<String> =
        store.getString(
            key = "extension_repo_metadata",
            defaultValue = "{}",
        )

    override fun installedExtensionsOrder(): Preference<Int> =
        store.getInt(
            PreferenceKeys.INSTALLED_EXTENSIONS_ORDER,
            InstalledExtensionsOrder.Name.value,
        )

    override fun showBrowseSearchHistory(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_BROWSE_SEARCH_HISTORY,
            true,
        )

    override fun browseSearchHistory(): Preference<String> =
        store.getString(
            key = PreferenceKeys.BROWSE_SEARCH_HISTORY,
            defaultValue = "[]",
        )

    override fun savedSearches(): Preference<String> =
        store.getString(
            key = PreferenceKeys.SAVED_SEARCHES,
            defaultValue = "[]",
        )

    override fun trustedExtensions(): Preference<Set<String>> = store.getStringSet("trusted_extensions", emptySet())

    override fun extensionUpdatesCount(): Preference<Int> = store.getInt("ext_updates_count", 0)

    override fun localSourceFolders(): Preference<String> =
        store.getString(key = "local_source_folders", defaultValue = "")

    override fun toggledExtensionGroups(): Preference<Set<String>> =
        store.getStringSet(key = "toggled_extension_groups", defaultValue = emptySet())
}
