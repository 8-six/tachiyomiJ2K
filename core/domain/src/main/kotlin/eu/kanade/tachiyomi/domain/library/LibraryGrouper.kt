package eu.kanade.tachiyomi.domain.library

import java.util.Locale

// From the works that go on to those that ended, with the unknown last.
private val StatusOrder =
    listOf(
        PublicationStatus.ONGOING,
        PublicationStatus.ON_HIATUS,
        PublicationStatus.PUBLISHING_FINISHED,
        PublicationStatus.COMPLETED,
        PublicationStatus.LICENSED,
        PublicationStatus.CANCELLED,
        PublicationStatus.UNKNOWN,
    )

object LibraryGrouper {
    fun group(
        entries: List<LibraryEntry>,
        grouping: LibraryGrouping,
    ): List<LibraryGroup> {
        if (entries.isEmpty()) return emptyList()

        return when (grouping) {
            LibraryGrouping.UNGROUPED -> listOf(LibraryGroup(LibraryGroupKey.All, entries))
            LibraryGrouping.CATEGORY -> groupsByCategory(entries)
            LibraryGrouping.TAG -> LibraryNameGrouper.byTag(entries)
            LibraryGrouping.SOURCE -> groupsBySource(entries)
            LibraryGrouping.STATUS -> groupsByStatus(entries)
            LibraryGrouping.TRACKING_STATUS -> groupsByTracking(entries)
            LibraryGrouping.AUTHOR -> LibraryNameGrouper.byAuthor(entries)
            LibraryGrouping.LANGUAGE -> groupsByLanguage(entries)
            LibraryGrouping.MEDIA_KIND -> groupsByKind(entries)
        }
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

    private fun groupsByStatus(entries: List<LibraryEntry>): List<LibraryGroup> =
        groupedBy(entries) { entry -> listOf(LibraryGroupKey.Publication(entry.details.publication.status)) }
            .sortedBy { group -> StatusOrder.indexOf((group.key as LibraryGroupKey.Publication).status) }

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

    private fun groupsByLanguage(entries: List<LibraryEntry>): List<LibraryGroup> =
        groupedBy(entries) { entry ->
            listOf(LibraryGroupKey.Language(LibraryText.nonBlank(entry.details.source.languageTag)))
        }.sortedWith(
            compareByName { key ->
                (key as LibraryGroupKey.Language).languageTag?.let { tag -> Locale.forLanguageTag(tag).displayName }
            },
        )

    private fun groupsByKind(entries: List<LibraryEntry>): List<LibraryGroup> =
        groupedBy(entries) { entry -> listOf(LibraryGroupKey.Kind(entry.kind)) }
            .sortedBy { group -> (group.key as LibraryGroupKey.Kind).kind }
}
