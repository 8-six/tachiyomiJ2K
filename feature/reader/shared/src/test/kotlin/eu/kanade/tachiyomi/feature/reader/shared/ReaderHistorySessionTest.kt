package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReaderHistorySessionTest {
    private data class Reading(
        val chapterPath: String,
        val readAt: Long,
        val durationMillis: Long,
    )

    private val readings = mutableListOf<Reading>()
    private var now = 1_000L
    private val session =
        ReaderHistorySession(
            key = WorkKey(sourceId = 1L, path = "/work"),
            history = { _, chapterPath, readAt, duration -> readings += Reading(chapterPath, readAt, duration) },
            clock = { now },
        )

    @Test
    fun `a chapter is kept when the next one opens and when the reader pauses`() {
        session.onResumed()
        session.onOpened("/1")
        now += 300L
        session.onOpened("/2")
        now += 50L
        session.onPaused()

        assertEquals(
            listOf(
                Reading(chapterPath = "/1", readAt = 1_300L, durationMillis = 300L),
                Reading(chapterPath = "/2", readAt = 1_350L, durationMillis = 50L),
            ),
            readings,
        )
    }

    @Test
    fun `time away from the reader does not count`() {
        session.onOpened("/1")
        now += 100L
        session.onPaused()
        now += 5_000L
        session.onResumed()
        now += 20L
        session.onPaused()

        assertEquals(listOf(100L, 20L), readings.map { reading -> reading.durationMillis })
    }

    @Test
    fun `the same chapter loaded again stays one reading`() {
        session.onOpened("/1")
        now += 10L
        session.onOpened("/1")
        now += 10L
        session.onPaused()

        assertEquals(listOf(Reading(chapterPath = "/1", readAt = 1_020L, durationMillis = 20L)), readings)
    }

    @Test
    fun `a reader that never showed a chapter keeps nothing`() {
        session.onResumed()
        session.onPaused()

        assertEquals(emptyList<Reading>(), readings)
    }
}
