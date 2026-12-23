package eu.kanade.tachiyomi.feature.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CoverFrameTest {
    @Test
    fun `a wide picture opens on its middle at full height`() {
        val frame = centeredFrame(width = 300, height = 300)

        assertEquals(CoverCrop(left = 50, top = 0, right = 250, bottom = 300), frame.crop())
        assertTrue(frame.hasMoreLeft && frame.hasMoreRight)
        assertFalse(frame.hasMoreAbove || frame.hasMoreBelow)
    }

    @Test
    fun `a tall picture opens on its middle at full width`() {
        val frame = centeredFrame(width = 200, height = 500)

        assertEquals(CoverCrop(left = 0, top = 100, right = 200, bottom = 400), frame.crop())
    }

    @Test
    fun `a cover shaped picture is kept whole`() {
        val frame = centeredFrame(width = 1_000, height = 1_500)

        assertEquals(CoverCrop(left = 0, top = 0, right = 1_000, bottom = 1_500), frame.crop())
        assertFalse(frame.hasMoreLeft || frame.hasMoreRight || frame.hasMoreAbove || frame.hasMoreBelow)
    }

    @Test
    fun `zooming shows less around the middle`() {
        val frame = centeredFrame(width = 200, height = 300).zoomedBy(2f)

        assertEquals(CoverCrop(left = 50, top = 75, right = 150, bottom = 225), frame.crop())
    }

    @Test
    fun `zooming at a corner keeps the corner`() {
        val frame = centeredFrame(width = 200, height = 300).zoomedBy(2f, x = 1f, y = 1f)

        assertEquals(CoverCrop(left = 100, top = 150, right = 200, bottom = 300), frame.crop())
    }

    @Test
    fun `the frame never leaves the picture`() {
        val frame = centeredFrame(width = 200, height = 300).zoomedBy(2f)

        assertEquals(CoverCrop(left = 0, top = 0, right = 100, bottom = 150), frame.movedBy(x = -9f, y = -9f).crop())
        assertEquals(CoverCrop(left = 100, top = 150, right = 200, bottom = 300), frame.movedBy(x = 9f, y = 9f).crop())
    }

    @Test
    fun `the zoom stops at its limits`() {
        val frame = centeredFrame(width = 200, height = 300)

        assertEquals(frame, frame.zoomedBy(0.1f))
        assertEquals(COVER_FRAME_MAX_ZOOM, frame.zoomedBy(99f).zoom)
    }

    @Test
    fun `a picture of one pixel still gives a picture`() {
        val crop = centeredFrame(width = 1, height = 1).zoomedBy(99f).crop()

        assertEquals(CoverCrop(left = 0, top = 0, right = 1, bottom = 1), crop)
    }
}
