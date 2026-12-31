package eu.kanade.tachiyomi.domain.library

object LibraryGrouper {
    fun group(
        entries: List<LibraryEntry>,
        grouping: LibraryGrouping,
    ): List<LibraryGroup> {
        if (entries.isEmpty()) return emptyList()

        return when (grouping) {
            LibraryGrouping.UNGROUPED -> listOf(LibraryGroup(LibraryGroupKey.All, entries))
            LibraryGrouping.CATEGORY -> groupsByCategory(entries)
            LibraryGrouping.TAG -> groupsByTag(entries)
            LibraryGrouping.SOURCE -> groupsBySource(entries)
            LibraryGrouping.STATUS -> groupsByStatus(entries)
            LibraryGrouping.TRACKING_STATUS -> groupsByTracking(entries)
            LibraryGrouping.AUTHOR -> groupsByAuthor(entries)
            LibraryGrouping.LANGUAGE -> groupsByLanguage(entries)
            LibraryGrouping.MEDIA_KIND -> groupsByKind(entries)
        }
    }

    private fun groupedBy(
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

    private fun groupsByCategory(entries: List<LibraryEntry>): List<LibraryGroup> {
        val groups =
            groupedBy(entries) { entry -> listOf(LibraryGroupKey.Category(entry.details.category)) }

        return groups.sortedWith { first, second ->
            val firstCategory = (first.key as LibraryGroupKey.Category).category
            val secondCategory = (second.key as LibraryGroupKey.Category).category

            when {
                firstCategory == secondCategory -> {
                    0
                }

                firstCategory == null -> {
                    1
                }

                secondCategory == null -> {
                    -1
                }

                firstCategory.order != secondCategory.order -> {
                    firstCategory.order.compareTo(secondCategory.order)
                }

                else -> {
                    NaturalOrderComparator.compare(
                        first = firstCategory.name,
                        second = secondCategory.name,
                    )
                }
            }
        }
    }

    private fun groupsByTag(entries: List<LibraryEntry>): List<LibraryGroup> {
        val groups =
            groupedBy(entries) { entry ->
                val tags =
                    entry.details.content.tags
                        .asSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .toList()

                if (tags.isEmpty()) {
                    listOf(LibraryGroupKey.Tag(name = null))
                } else {
                    tags.map { LibraryGroupKey.Tag(name = it) }
                }
            }

        return groups.sortedWith(compareByName { key -> (key as LibraryGroupKey.Tag).name })
    }

    private fun groupsBySource(entries: List<LibraryEntry>): List<LibraryGroup> {
        val groups =
            groupedBy(entries) { entry ->
                listOf(
                    LibraryGroupKey.Source(
                        sourceId = entry.key.sourceId,
                        name = entry.details.source.name,
                    ),
                )
            }

        return groups.sortedWith { first, second ->
            val firstKey = first.key as LibraryGroupKey.Source
            val secondKey = second.key as LibraryGroupKey.Source
            val nameCompare =
                NaturalOrderComparator.compare(
                    first = firstKey.name,
                    second = secondKey.name,
                )

            if (nameCompare != 0) nameCompare else firstKey.sourceId.compareTo(secondKey.sourceId)
        }
    }

    private fun groupsByStatus(entries: List<LibraryEntry>): List<LibraryGroup> {
        val groups =
            groupedBy(entries) { entry ->
                listOf(LibraryGroupKey.Publication(entry.details.publication.status))
            }

        return groups.sortedWith { first, second ->
            val firstKey = first.key as LibraryGroupKey.Publication
            val secondKey = second.key as LibraryGroupKey.Publication

            NaturalOrderComparator.compare(
                first = firstKey.status.name,
                second = secondKey.status.name,
            )
        }
    }

    private fun groupsByTracking(entries: List<LibraryEntry>): List<LibraryGroup> {
        val groups =
            groupedBy(entries) { entry ->
                listOf(LibraryGroupKey.Tracking(entry.details.activity.tracking.status))
            }

        return groups.sortedWith { first, second ->
            val firstKey = first.key as LibraryGroupKey.Tracking
            val secondKey = second.key as LibraryGroupKey.Tracking

            when {
                firstKey.status == secondKey.status -> 0
                firstKey.status == null -> 1
                secondKey.status == null -> -1
                else -> firstKey.status.compareTo(secondKey.status)
            }
        }
    }

    private fun groupsByAuthor(entries: List<LibraryEntry>): List<LibraryGroup> {
        val groups =
            groupedBy(entries) { entry ->
                val credits = entry.details.credits
                val names =
                    LibraryText.personNames(
                        author = credits.author,
                        artist = credits.artist,
                    )

                if (names.isEmpty()) {
                    listOf(LibraryGroupKey.Author(name = null))
                } else {
                    names.map { LibraryGroupKey.Author(name = it) }
                }
            }

        return groups.sortedWith(compareByName { key -> (key as LibraryGroupKey.Author).name })
    }

    private fun groupsByLanguage(entries: List<LibraryEntry>): List<LibraryGroup> {
        val groups =
            groupedBy(entries) { entry ->
                val language = LibraryText.nonBlank(entry.details.source.languageTag)

                listOf(LibraryGroupKey.Language(language))
            }

        return groups.sortedWith(
            compareByName { key -> (key as LibraryGroupKey.Language).languageTag },
        )
    }

    private fun groupsByKind(entries: List<LibraryEntry>): List<LibraryGroup> =
        groupedBy(entries) { entry -> listOf(LibraryGroupKey.Kind(entry.kind)) }
            .sortedBy { group -> (group.key as LibraryGroupKey.Kind).kind }

    private fun compareByName(nameOf: (LibraryGroupKey) -> String?): Comparator<LibraryGroup> =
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
}
