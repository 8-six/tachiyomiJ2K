package eu.kanade.tachiyomi.data.reader

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageUploadTest {
    @Test
    fun `an ordinary page is uploaded ahead and a very tall one is not`() {
        assertTrue(isUploadedAhead(width = 1600, height = 2400))
        assertFalse(isUploadedAhead(width = 800, height = 20_000))
    }
}
