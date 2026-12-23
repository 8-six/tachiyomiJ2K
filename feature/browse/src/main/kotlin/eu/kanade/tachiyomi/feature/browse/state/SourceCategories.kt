package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/**
 * J2K's `SourceCategories`: groups of sources the user names, stored as one JSON map of a name to source ids. A value
 * that cannot be read counts as no categories.
 */
class SourceCategories(
    private val preferences: Preferences,
) {
    fun changes(): Flow<Map<String, Set<Long>>> = preferences.sourceCategories().changes().map(::decode)

    fun all(): Map<String, Set<Long>> = decode(preferences.sourceCategories().get())

    /** Stores [categories]; a list limited to one that is gone shows every source again. */
    fun save(categories: Map<String, Set<Long>>) {
        preferences.sourceCategories().set(Json.encodeToString(categories))

        for (active in listOf(preferences.globalSearchSourceCategory(), preferences.browseSourceCategory())) {
            if (active.get().isNotEmpty() && active.get() !in categories) active.set("")
        }
    }

    private fun decode(stored: String): Map<String, Set<Long>> =
        try {
            Json.decodeFromString<Map<String, Set<Long>>>(stored)
        } catch (_: IllegalArgumentException) {
            // Bad JSON and a bad number inside good JSON.
            emptyMap()
        }
}

/** The source ids [name] limits a list to; J2K limits nothing for an empty or unknown name. */
internal fun Map<String, Set<Long>>.idsOf(name: String): Set<Long>? = if (name.isBlank()) null else this[name]
