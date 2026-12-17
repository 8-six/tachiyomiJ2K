package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PendingTrackUpdateTest {
    @Test
    fun `an entry reads back the same, colons in the path included`() {
        val update = PendingTrackUpdate(key = WorkKey(sourceId = -7L, path = "/a:b/c"), syncId = 3, chapter = 12.5f)

        assertEquals(update, PendingTrackUpdate.decode(update.toEntry()))
    }

    @Test
    fun `an entry it can't read is null, J2K's own format too`() {
        assertNull(PendingTrackUpdate.decode("12:1:4.0"))
        assertNull(PendingTrackUpdate.decode("1:x:2:/path"))
        assertNull(PendingTrackUpdate.decode("1:2.0:2:"))
        assertNull(PendingTrackUpdate.decode(""))
    }
}
