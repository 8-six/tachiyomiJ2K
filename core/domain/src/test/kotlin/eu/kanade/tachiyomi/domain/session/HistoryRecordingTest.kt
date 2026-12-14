package eu.kanade.tachiyomi.domain.session

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class HistoryRecordingTest {
    @Test
    fun `recording history inserts a new entry with session duration`() {
        val workKey = testWorkKey()
        val first =
            HistoryEntry(
                workKey = workKey,
                chapterPath = "/1",
                lastReadAt = 100L,
                readDurationMillis = 10L,
            )

        val result =
            recordHistory(
                entries = listOf(first),
                workKey = workKey,
                chapterPath = "/2",
                readAt = 200L,
                sessionDurationMillis = 30L,
            )

        assertEquals(
            listOf(
                first,
                HistoryEntry(workKey = workKey, chapterPath = "/2", lastReadAt = 200L, readDurationMillis = 30L),
            ),
            result,
        )
    }

    @Test
    fun `recording existing history accumulates duration and updates time`() {
        val workKey = testWorkKey()
        val first =
            HistoryEntry(
                workKey = workKey,
                chapterPath = "/1",
                lastReadAt = 100L,
                readDurationMillis = 10L,
            )

        val result =
            recordHistory(
                entries = listOf(first),
                workKey = workKey,
                chapterPath = "/1",
                readAt = 250L,
                sessionDurationMillis = 40L,
            )

        assertEquals(
            listOf(HistoryEntry(workKey = workKey, chapterPath = "/1", lastReadAt = 250L, readDurationMillis = 50L)),
            result,
        )
    }

    @Test
    fun `an older read time does not regress last read`() {
        val workKey = testWorkKey()
        val first =
            HistoryEntry(
                workKey = workKey,
                chapterPath = "/1",
                lastReadAt = 300L,
                readDurationMillis = 10L,
            )

        val result =
            recordHistory(
                entries = listOf(first),
                workKey = workKey,
                chapterPath = "/1",
                readAt = 200L,
                sessionDurationMillis = 5L,
            )

        assertEquals(
            listOf(HistoryEntry(workKey = workKey, chapterPath = "/1", lastReadAt = 300L, readDurationMillis = 15L)),
            result,
        )
    }

    @Test
    fun `history entries are keyed by work and chapter path`() {
        val firstWork = testWorkKey(sourceId = 1L, path = "/first")
        val secondWork = testWorkKey(sourceId = 2L, path = "/first")
        val first =
            HistoryEntry(
                workKey = firstWork,
                chapterPath = "/1",
                lastReadAt = 100L,
                readDurationMillis = 10L,
            )
        val otherWork =
            HistoryEntry(
                workKey = secondWork,
                chapterPath = "/1",
                lastReadAt = 150L,
                readDurationMillis = 20L,
            )

        val result =
            recordHistory(
                entries = listOf(first, otherWork),
                workKey = firstWork,
                chapterPath = "/1",
                readAt = 200L,
                sessionDurationMillis = 5L,
            )

        assertEquals(
            listOf(
                otherWork,
                HistoryEntry(workKey = firstWork, chapterPath = "/1", lastReadAt = 200L, readDurationMillis = 15L),
            ),
            result,
        )
    }

    @Test
    fun `recency order sorts newest first with deterministic ties`() {
        val first =
            HistoryEntry(
                workKey = testWorkKey(sourceId = 2L, path = "/work"),
                chapterPath = "/1",
                lastReadAt = 100L,
                readDurationMillis = 0L,
            )
        val second =
            HistoryEntry(
                workKey = testWorkKey(sourceId = 1L, path = "/work"),
                chapterPath = "/2",
                lastReadAt = 100L,
                readDurationMillis = 0L,
            )
        val newest =
            HistoryEntry(
                workKey = testWorkKey(sourceId = 3L, path = "/work"),
                chapterPath = "/1",
                lastReadAt = 200L,
                readDurationMillis = 0L,
            )
        val tieFirst =
            HistoryEntry(
                workKey = testWorkKey(sourceId = 1L, path = "/work"),
                chapterPath = "/1",
                lastReadAt = 100L,
                readDurationMillis = 0L,
            )

        val result = historyByRecency(entries = listOf(first, second, newest, tieFirst))

        assertEquals(listOf(newest, tieFirst, second, first), result)
    }

    @Test
    fun `negative history values are rejected`() {
        val workKey = testWorkKey()

        assertThrows(IllegalArgumentException::class.java) {
            recordHistory(
                entries = emptyList(),
                workKey = workKey,
                chapterPath = "/1",
                readAt = -1L,
                sessionDurationMillis = 0L,
            )
        }

        assertThrows(IllegalArgumentException::class.java) {
            recordHistory(
                entries = emptyList(),
                workKey = workKey,
                chapterPath = "/1",
                readAt = 0L,
                sessionDurationMillis = -1L,
            )
        }
    }
}
