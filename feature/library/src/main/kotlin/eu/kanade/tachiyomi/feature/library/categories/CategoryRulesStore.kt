package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** Reads and writes [CategoryRules] in J2K's preference keys, where ids are kept as strings. */
internal class CategoryRulesStore(
    private val preferences: Preferences,
) {
    fun read(): CategoryRules =
        CategoryRules(
            isDownloadingNew = preferences.downloadNewChapters().get(),
            downloadIncluded = preferences.downloadNewChaptersInCategories().ids(),
            downloadExcluded = preferences.excludeCategoriesInDownloadNew().ids(),
            updateInterval = preferences.libraryUpdateInterval().get(),
            updateIncluded = preferences.libraryUpdateCategories().ids(),
            updateExcluded = preferences.libraryUpdateCategoriesExclude().ids(),
        )

    /** Saves the boxes of the category of [ids], which go from [before] to [after], and returns the rules after it. */
    fun apply(
        ids: Set<Long>,
        before: CategoryFlags,
        after: CategoryFlags,
    ): CategoryRules {
        val current = read()
        val updated = current.applied(ids = ids, before = before, after = after)

        write(before = current, after = updated)

        return updated
    }

    // Writes only what changed, so other ids a list holds (such as other kinds') stay as they are.
    private fun write(
        before: CategoryRules,
        after: CategoryRules,
    ) {
        if (after.isDownloadingNew != before.isDownloadingNew) {
            preferences.downloadNewChapters().set(after.isDownloadingNew)
        }

        if (after.updateInterval != before.updateInterval) {
            preferences.libraryUpdateInterval().set(after.updateInterval)
        }

        preferences
            .downloadNewChaptersInCategories()
            .replace(before = before.downloadIncluded, after = after.downloadIncluded)
        preferences
            .excludeCategoriesInDownloadNew()
            .replace(before = before.downloadExcluded, after = after.downloadExcluded)
        preferences.libraryUpdateCategories().replace(before = before.updateIncluded, after = after.updateIncluded)
        preferences
            .libraryUpdateCategoriesExclude()
            .replace(before = before.updateExcluded, after = after.updateExcluded)
    }
}

private fun Preference<Set<String>>.ids(): Set<Long> = get().mapNotNullTo(mutableSetOf()) { id -> id.toLongOrNull() }

private fun Preference<Set<String>>.replace(
    before: Set<Long>,
    after: Set<Long>,
) {
    if (before != after) {
        val removed = (before - after).map { id -> id.toString() }.toSet()
        val added = (after - before).map { id -> id.toString() }

        set(get() - removed + added)
    }
}
