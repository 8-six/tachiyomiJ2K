package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.domain.library.TrackingStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TrackingStatusMapperTest {
    @Test
    fun `known services map their status codes and unknown codes stay null`() {
        assertEquals(TrackingStatus.READING, TrackingStatusMapper.map(syncId = 2, status = 1))
        assertEquals(TrackingStatus.ON_HOLD, TrackingStatusMapper.map(syncId = 2, status = 3))
        assertEquals(TrackingStatus.PLANNED, TrackingStatusMapper.map(syncId = 5, status = 1))
        assertEquals(TrackingStatus.REREADING, TrackingStatusMapper.map(syncId = 1, status = 7))
        assertEquals(TrackingStatus.DROPPED, TrackingStatusMapper.map(syncId = 7, status = 3))
        assertNull(TrackingStatusMapper.map(syncId = 2, status = 99))
        assertNull(TrackingStatusMapper.map(syncId = 99, status = 1))
    }
}
