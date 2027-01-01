@file:Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.

package eu.kanade.tachiyomi.core.preferences

@Suppress("ComplexInterface") // J2K groups these preference accessors in one interface.
interface BrowsePreferences {
    /** J2K's list of every source. Here a source follows the library, or [sourceLayouts]; kept for backups. */
    fun browseAsList(): Preference<Boolean>

    /** The sources that do not show their works as the library does: one `id<TAB>layout` line for each. */
    fun sourceLayouts(): Preference<String>

    fun enabledLanguages(): Preference<Set<String>>

    fun sourceSorting(): Preference<Int>

    fun anilistScoreType(): Preference<String>

    fun automaticExtUpdates(): Preference<Boolean>

    fun extensionRepos(): Preference<Set<String>>

    fun disabledExtensionRepos(): Preference<Set<String>>

    /** Raw JSON map, `"{}"` when absent; J2K serializes `Map<String, RepoMetadata>`. */
    fun extensionRepoMetadata(): Preference<String>

    fun installedExtensionsOrder(): Preference<Int>

    fun showBrowseSearchHistory(): Preference<Boolean>

    /** Raw JSON list, `"[]"` when absent; J2K serializes `List<SearchHistoryEntry>`. */
    fun browseSearchHistory(): Preference<String>

    /** Raw JSON list, `"[]"` when absent; J2K serializes `List<SearchHistoryEntry>`. */
    fun savedSearches(): Preference<String>

    fun trustedExtensions(): Preference<Set<String>>

    fun extensionUpdatesCount(): Preference<Int>

    /** Storage access tree URIs read by the local source, one per line, in the order they were added. */
    fun localSourceFolders(): Preference<String>

    /** The groups of the Extensions tab that are not as they start: closed, or open for the ones that start so. */
    fun toggledExtensionGroups(): Preference<Set<String>>
}
