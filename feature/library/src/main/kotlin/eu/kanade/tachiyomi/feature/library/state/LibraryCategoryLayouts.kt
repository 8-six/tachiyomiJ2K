package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryGroupKey

private const val ENTRY_SEPARATOR = '\n'
private const val FIELD_SEPARATOR = '\t'
private const val CATEGORY_PREFIX = "category:"

// How a category was written before it had a key of its own: its number alone, or before that its description.
private val NumberedCategory = Regex("""^-?\d+$""")
private val DescribedCategory = Regex("""^Category\(category=(?:null|LibraryCategory\(id=(\d+),.*)\)$""")

/** Names this section in the stored layouts and in the list, the same after its category is renamed or moved. */
internal fun LibrarySection.sectionId(): String {
    val groupKey = key

    return if (groupKey is LibraryGroupKey.Category) {
        categorySectionId(groupKey.category?.id ?: UNCATEGORIZED_CATEGORY_ID)
    } else {
        collapseKey ?: groupKey.toString()
    }
}

/** The [sectionId] of the category [id], which has one before it holds a work. */
internal fun categorySectionId(id: Long): String = "$CATEGORY_PREFIX$id"

/**
 * These settings with [layout] on the category named [sectionId], which gives each category a layout of its own, or
 * on all of them when it is null.
 */
internal fun LibraryDisplaySettings.withLayout(
    layout: LibraryLayout,
    sectionId: String? = null,
): LibraryDisplaySettings {
    if (sectionId == null) return copy(layout = layout, isLayoutPerCategory = false, categoryLayouts = emptyMap())

    // The layouts kept from the last time each category had one do not come back by surprise.
    val kept = if (isLayoutPerCategory) categoryLayouts else emptyMap()

    return copy(isLayoutPerCategory = true, categoryLayouts = kept + (sectionId to layout))
}

/** The stored form of the per-category layouts: one `key<TAB>layout` line per category. */
internal fun decodeCategoryLayouts(stored: String): Map<String, LibraryLayout> {
    val lines = stored.split(ENTRY_SEPARATOR).sortedBy { line -> line.startsWith(CATEGORY_PREFIX) }
    val pairs =
        lines.mapNotNull { line ->
            val parts = line.split(FIELD_SEPARATOR)
            val value = parts.getOrNull(1)?.toIntOrNull()

            if (parts.size == 2 && value != null) currentId(parts[0]) to LibraryLayout.fromStored(value) else null
        }

    // A line in the present form holds the newer choice.
    return pairs.toMap()
}

private fun currentId(stored: String): String {
    val described = DescribedCategory.find(stored)
    val id = if (described == null) NumberedCategory.find(stored)?.value else described.groupValues[1]

    return if (id == null) stored else "$CATEGORY_PREFIX${id.ifEmpty { UNCATEGORIZED_CATEGORY_ID.toString() }}"
}

internal fun encodeCategoryLayouts(layouts: Map<String, LibraryLayout>): String =
    layouts.entries.joinToString(ENTRY_SEPARATOR.toString()) { (key, layout) ->
        "$key$FIELD_SEPARATOR${layout.storedValue}"
    }
