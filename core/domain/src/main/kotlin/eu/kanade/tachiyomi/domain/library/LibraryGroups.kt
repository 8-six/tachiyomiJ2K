package eu.kanade.tachiyomi.domain.library

internal fun groupedBy(
    entries: List<LibraryEntry>,
    keysOf: (LibraryEntry) -> List<LibraryGroupKey>,
): List<LibraryGroup> {
    val buckets = linkedMapOf<LibraryGroupKey, MutableList<LibraryEntry>>()

    for (entry in entries) {
        for (key in keysOf(entry).distinct()) {
            buckets.getOrPut(key) { mutableListOf() }.add(entry)
        }
    }

    return buckets.map { (key, values) -> LibraryGroup(key, values.toList()) }
}

/** By the name of the group, with the ones that have none last. */
internal fun compareByName(nameOf: (LibraryGroupKey) -> String?): Comparator<LibraryGroup> =
    Comparator { first, second ->
        val firstName = nameOf(first.key)
        val secondName = nameOf(second.key)

        when {
            firstName == secondName -> {
                0
            }

            firstName == null -> {
                1
            }

            secondName == null -> {
                -1
            }

            else -> {
                NaturalOrderComparator.compare(
                    first = firstName,
                    second = secondName,
                )
            }
        }
    }
