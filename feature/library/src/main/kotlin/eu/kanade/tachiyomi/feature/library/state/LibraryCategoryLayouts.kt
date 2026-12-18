package eu.kanade.tachiyomi.feature.library.state

private const val ENTRY_SEPARATOR = '\n'
private const val FIELD_SEPARATOR = '\t'

/** The stored form of the per-category layouts: one `key<TAB>layout` line per category. */
internal fun decodeCategoryLayouts(stored: String): Map<String, LibraryLayout> {
    val pairs =
        stored.split(ENTRY_SEPARATOR).mapNotNull { line ->
            val parts = line.split(FIELD_SEPARATOR)
            val value = parts.getOrNull(1)?.toIntOrNull()

            if (parts.size == 2 && value != null) parts[0] to LibraryLayout.fromStored(value) else null
        }

    return pairs.toMap()
}

internal fun encodeCategoryLayouts(layouts: Map<String, LibraryLayout>): String =
    layouts.entries.joinToString(ENTRY_SEPARATOR.toString()) { (key, layout) ->
        "$key$FIELD_SEPARATOR${layout.storedValue}"
    }
