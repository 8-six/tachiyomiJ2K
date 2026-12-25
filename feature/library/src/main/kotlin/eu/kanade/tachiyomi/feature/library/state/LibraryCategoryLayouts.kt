package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryGroupKey

private const val ENTRY_SEPARATOR = '\n'
private const val FIELD_SEPARATOR = '\t'
private const val CATEGORY_PREFIX = "category:"

// How a category was written before it had a key of its own: with its name, order and sort, which all change.
private val DescribedCategory = Regex("""^Category\(category=(?:null|LibraryCategory\(id=(\d+),.*)\)$""")

/** Names this section in the stored layouts and in the list, the same after its category is renamed or moved. */
internal fun LibrarySection.sectionId(): String {
    val groupKey = key

    return if (groupKey is LibraryGroupKey.Category) {
        "$CATEGORY_PREFIX${groupKey.category?.id ?: UNCATEGORIZED_CATEGORY_ID}"
    } else {
        collapseKey ?: groupKey.toString()
    }
}

/** The stored form of the per-category layouts: one `key<TAB>layout` line per category. */
internal fun decodeCategoryLayouts(stored: String): Map<String, LibraryLayout> {
    val pairs =
        stored.split(ENTRY_SEPARATOR).mapNotNull { line ->
            val parts = line.split(FIELD_SEPARATOR)
            val value = parts.getOrNull(1)?.toIntOrNull()

            if (parts.size == 2 && value != null) currentId(parts[0]) to LibraryLayout.fromStored(value) else null
        }

    return pairs.toMap()
}

private fun currentId(stored: String): String {
    val described = DescribedCategory.find(stored) ?: return stored
    val id = described.groupValues[1].ifEmpty { UNCATEGORIZED_CATEGORY_ID.toString() }

    return "$CATEGORY_PREFIX$id"
}

internal fun encodeCategoryLayouts(layouts: Map<String, LibraryLayout>): String =
    layouts.entries.joinToString(ENTRY_SEPARATOR.toString()) { (key, layout) ->
        "$key$FIELD_SEPARATOR${layout.storedValue}"
    }
