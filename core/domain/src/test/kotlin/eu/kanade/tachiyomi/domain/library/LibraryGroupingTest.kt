package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryGroupingTest {
    @Test
    fun `ungrouped returns one group with every entry`() {
        val entries = listOf(entry(workKey("/a"), "A"), entry(workKey("/b"), "B"))

        val groups = LibraryGrouping.UNGROUPED.grouped(entries)

        assertEquals(listOf(LibraryGroup(LibraryGroupKey.All, entries)), groups)
    }

    @Test
    fun `empty entries produce no groups`() {
        for (grouping in LibraryGrouping.entries) {
            assertTrue(grouping.grouped(emptyList()).isEmpty())
        }
    }

    @Test
    fun `category grouping orders by category order and puts uncategorized last`() {
        val second = entry(workKey("/b"), "B", details = LibraryDetails(category = LibraryCategory(2, "Beta", 2)))
        val first = entry(workKey("/a"), "A", details = LibraryDetails(category = LibraryCategory(1, "Alpha", 1)))
        val none = entry(workKey("/none"), "None")
        val entries = listOf(second, none, first)

        val groups = LibraryGrouping.CATEGORY.grouped(entries)

        assertEquals(
            listOf(
                LibraryGroupKey.Category(LibraryCategory(1, "Alpha", 1)),
                LibraryGroupKey.Category(LibraryCategory(2, "Beta", 2)),
                LibraryGroupKey.Category(null),
            ),
            groups.map { it.key },
        )
        assertEquals(listOf(second), groups[1].entries)
        assertEquals(listOf(none), groups[2].entries)
    }

    @Test
    fun `tag grouping puts an entry in every tag and blank tags in the null group`() {
        val multi =
            entry(
                key = workKey("/multi"),
                title = "Multi",
                details = LibraryDetails(content = LibraryContent(tags = listOf(" Action ", "Comedy", "action", " "))),
            )
        val blank = entry(workKey("/blank"), "Blank")
        val entries = listOf(multi, blank)

        val groups = LibraryGrouping.TAG.grouped(entries)

        assertEquals(
            listOf(
                LibraryGroupKey.Tag("Action"),
                LibraryGroupKey.Tag("action"),
                LibraryGroupKey.Tag("Comedy"),
                LibraryGroupKey.Tag(null),
            ),
            groups.map { it.key },
        )
        assertEquals(listOf(multi), groups[0].entries)
        assertEquals(listOf(multi), groups[2].entries)
        assertEquals(listOf(blank), groups[3].entries)
    }

    @Test
    fun `source grouping merges the same source and sorts by name`() {
        val zeta1 =
            entry(workKey("/z1", sourceId = 2L), "Z1", details = LibraryDetails(source = LibrarySource(name = "Zeta")))
        val alpha =
            entry(workKey("/a", sourceId = 3L), "A", details = LibraryDetails(source = LibrarySource(name = "Alpha")))
        val zeta2 =
            entry(workKey("/z2", sourceId = 2L), "Z2", details = LibraryDetails(source = LibrarySource(name = "Zeta")))
        val entries = listOf(zeta1, alpha, zeta2)

        val groups = LibraryGrouping.SOURCE.grouped(entries)

        assertEquals(
            listOf(
                LibraryGroupKey.Source(sourceId = 3L, name = "Alpha"),
                LibraryGroupKey.Source(sourceId = 2L, name = "Zeta"),
            ),
            groups.map { it.key },
        )
        assertEquals(listOf(zeta1, zeta2), groups[1].entries)
    }

    @Test
    fun `status grouping sorts by publication status name`() {
        val ongoing =
            entry(
                key = workKey("/ongoing"),
                title = "Ongoing",
                details = LibraryDetails(publication = LibraryPublication(status = PublicationStatus.ONGOING)),
            )
        val completed =
            entry(
                key = workKey("/completed"),
                title = "Completed",
                details = LibraryDetails(publication = LibraryPublication(status = PublicationStatus.COMPLETED)),
            )
        val entries = listOf(ongoing, completed)

        val groups = LibraryGrouping.STATUS.grouped(entries)

        assertEquals(
            listOf(
                LibraryGroupKey.Publication(PublicationStatus.COMPLETED),
                LibraryGroupKey.Publication(PublicationStatus.ONGOING),
            ),
            groups.map { it.key },
        )
    }

    @Test
    fun `tracking grouping uses semantic order and puts untracked last`() {
        val reading =
            entry(
                key = workKey("/reading"),
                title = "Reading",
                details =
                    LibraryDetails(
                        activity = LibraryActivity(tracking = LibraryTracking(status = TrackingStatus.READING)),
                    ),
            )
        val completed =
            entry(
                key = workKey("/completed"),
                title = "Completed",
                details =
                    LibraryDetails(
                        activity = LibraryActivity(tracking = LibraryTracking(status = TrackingStatus.COMPLETED)),
                    ),
            )
        val untracked = entry(workKey("/untracked"), "Untracked")
        val entries = listOf(completed, untracked, reading)

        val groups = LibraryGrouping.TRACKING_STATUS.grouped(entries)

        assertEquals(
            listOf(
                LibraryGroupKey.Tracking(TrackingStatus.READING),
                LibraryGroupKey.Tracking(TrackingStatus.COMPLETED),
                LibraryGroupKey.Tracking(null),
            ),
            groups.map { it.key },
        )
    }

    @Test
    fun `author grouping splits author and artist names and puts missing last`() {
        val credited =
            entry(
                key = workKey("/credited"),
                title = "Credited",
                details = LibraryDetails(credits = LibraryCredits(author = "Maria, Joao", artist = "Maria / Ana")),
            )
        val missing = entry(workKey("/missing"), "Missing")
        val entries = listOf(credited, missing)

        val groups = LibraryGrouping.AUTHOR.grouped(entries)

        assertEquals(
            listOf(
                LibraryGroupKey.Author("Ana"),
                LibraryGroupKey.Author("Joao"),
                LibraryGroupKey.Author("Maria"),
                LibraryGroupKey.Author(null),
            ),
            groups.map { it.key },
        )
        assertEquals(listOf(credited), groups[2].entries)
        assertEquals(listOf(missing), groups[3].entries)
    }

    @Test
    fun `language grouping puts blank languages in the null group last`() {
        val pt = entry(workKey("/pt"), "Pt", details = LibraryDetails(source = LibrarySource(languageTag = "pt-BR")))
        val en = entry(workKey("/en"), "En", details = LibraryDetails(source = LibrarySource(languageTag = "en")))
        val blank =
            entry(workKey("/blank"), "Blank", details = LibraryDetails(source = LibrarySource(languageTag = " ")))
        val entries = listOf(pt, blank, en)

        val groups = LibraryGrouping.LANGUAGE.grouped(entries)

        assertEquals(
            listOf(
                LibraryGroupKey.Language("en"),
                LibraryGroupKey.Language("pt-BR"),
                LibraryGroupKey.Language(null),
            ),
            groups.map { it.key },
        )
        assertEquals(listOf(blank), groups[2].entries)
    }
}
