package eu.kanade.tachiyomi.feature.reader.manga.components

import android.view.KeyEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReaderKeysTest {
    @Test
    fun `J2K's reader keys map to reader keys and others pass through`() {
        assertEquals(ReaderKey.VOLUME_DOWN, readerKeyOf(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertEquals(ReaderKey.SHOULDER_RIGHT, readerKeyOf(KeyEvent.KEYCODE_BUTTON_R1))
        assertEquals(ReaderKey.NEXT_PAGE, readerKeyOf(KeyEvent.KEYCODE_E))
        assertEquals(ReaderKey.RIGHT_CHAPTER, readerKeyOf(KeyEvent.KEYCODE_R))
        assertEquals(ReaderKey.MENU, readerKeyOf(KeyEvent.KEYCODE_BUTTON_START))
        assertNull(readerKeyOf(KeyEvent.KEYCODE_A))
    }
}
