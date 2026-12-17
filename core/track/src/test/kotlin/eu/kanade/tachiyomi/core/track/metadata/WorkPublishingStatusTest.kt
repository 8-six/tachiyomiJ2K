package eu.kanade.tachiyomi.core.track.metadata

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WorkPublishingStatusTest {
    @Test
    fun `the values are the ones J2K stores`() {
        assertEquals(
            listOf(0, 1, 2, 3, 4, 5, 6),
            listOf(
                WorkPublishingStatus.UNKNOWN,
                WorkPublishingStatus.ONGOING,
                WorkPublishingStatus.COMPLETED,
                WorkPublishingStatus.LICENSED,
                WorkPublishingStatus.PUBLISHING_FINISHED,
                WorkPublishingStatus.CANCELLED,
                WorkPublishingStatus.ON_HIATUS,
            ),
        )
    }
}
