package eu.kanade.tachiyomi.feature.downloads.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadSectionsBuilderTest {
    @Test
    fun `sections follow screen order and skip empty kinds`() {
        val sections =
            DownloadSectionsBuilder.build(
                listOf(
                    item("3", DownloadItemStatus.DOWNLOADED),
                    item("2", DownloadItemStatus.QUEUED),
                    item("1", DownloadItemStatus.DOWNLOADING),
                ),
            )

        assertEquals(
            listOf(DownloadSectionKind.DOWNLOADING, DownloadSectionKind.QUEUED, DownloadSectionKind.COMPLETED),
            sections.map { section -> section.kind },
        )
    }

    @Test
    fun `chapters group by source in the order the queue first reaches each source`() {
        val sections =
            DownloadSectionsBuilder.build(
                listOf(naruto("10"), item("1"), naruto("11"), item("5", work = "/berserk")),
            )
        val queued = sections.single()

        assertEquals(listOf("Bato.to", "MangaDex"), queued.sources.map { source -> source.name })
        assertEquals(listOf("Chapter 10", "Chapter 11"), queued.sources[0].items.map { it.chapterTitle })
        assertEquals(listOf("Chapter 1", "Chapter 5"), queued.sources[1].items.map { it.chapterTitle })
        assertEquals(4, queued.count)
    }

    @Test
    fun `failed chapters get their own section`() {
        val sections = DownloadSectionsBuilder.build(listOf(item("1", DownloadItemStatus.ERROR)))

        assertEquals(DownloadSectionKind.ERROR, sections.single().kind)
    }

    @Test
    fun `an empty queue has no sections`() {
        assertTrue(DownloadSectionsBuilder.build(emptyList()).isEmpty())
    }
}
