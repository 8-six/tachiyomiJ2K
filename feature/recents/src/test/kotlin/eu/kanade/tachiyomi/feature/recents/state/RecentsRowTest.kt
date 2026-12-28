package eu.kanade.tachiyomi.feature.recents.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class RecentsRowTest {
    @Test
    fun `one chapter is one row, joined or not`() {
        val item = item(1..1)

        assertEquals(listOf(RecentsRow.First(item)), rows(item))
        assertEquals(listOf(RecentsRow.First(item)), rows(item, isJoined = true))
    }

    @Test
    fun `up to four chapters all show, the newest beside the title`() {
        val item = item(1..4)

        assertEquals(listOf("/4", "/3", "/2", "/1"), rows(item).map(::name))
    }

    @Test
    fun `more than four show three and how many are left until the row is opened`() {
        val item = item(1..10)

        assertEquals(listOf("/10", "/9", "/8", "+7"), rows(item).map(::name))
        assertEquals(item.chapters.map { it.path }, rows(item, isOpen = true).map(::name))
    }

    @Test
    fun `joined chapters stand behind one line`() {
        val item = item(1..3)

        assertEquals(listOf("joined"), rows(item, isJoined = true).map(::name))
        assertEquals(
            listOf("joined", "/3", "/2", "/1"),
            rows(item, isJoined = true, isOpen = true).map(::name),
        )
    }

    private fun item(numbers: IntRange): RecentsItem =
        RecentsItem(
            key = "blue",
            work = recentsWork(id = 1L, title = "Blue Period"),
            chapters = itemChapters(numbers),
        )

    private fun rows(
        item: RecentsItem,
        isJoined: Boolean = false,
        isOpen: Boolean = false,
    ): List<RecentsRow> =
        RecentsDay(date = LocalDate.parse("2026-12-17"), items = listOf(item))
            .rows(isJoined = isJoined, openKeys = if (isOpen) setOf(item.key) else emptySet())

    private fun name(row: RecentsRow): String =
        when (row) {
            is RecentsRow.First -> row.chapter.path
            is RecentsRow.Joined -> "joined"
            is RecentsRow.Chapter -> row.chapter.path
            is RecentsRow.More -> "+${row.hidden}"
        }
}
