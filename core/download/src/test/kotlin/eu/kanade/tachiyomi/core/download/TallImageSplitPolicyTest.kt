package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TallImageSplitPolicyTest {
    @Test
    fun `tall images split only when enabled unanimated unsplit and taller than three to one`() {
        assertFalse(
            TallImageSplitPolicy.shouldSplit(
                enabled = false,
                fileName = "001.jpg",
                isAnimated = false,
                width = 100,
                height = 500,
            ),
        )
        assertFalse(
            TallImageSplitPolicy.shouldSplit(
                enabled = true,
                fileName = "001__001.jpg",
                isAnimated = false,
                width = 100,
                height = 500,
            ),
        )
        assertFalse(
            TallImageSplitPolicy.shouldSplit(
                enabled = true,
                fileName = "001.jpg",
                isAnimated = true,
                width = 100,
                height = 500,
            ),
        )
        assertFalse(
            TallImageSplitPolicy.shouldSplit(
                enabled = true,
                fileName = "001.jpg",
                isAnimated = false,
                width = 100,
                height = 300,
            ),
        )
        assertFalse(
            TallImageSplitPolicy.shouldSplit(
                enabled = true,
                fileName = "001.jpg",
                isAnimated = false,
                width = 100,
                height = 399,
            ),
        )
        assertTrue(
            TallImageSplitPolicy.shouldSplit(
                enabled = true,
                fileName = "001.jpg",
                isAnimated = false,
                width = 100,
                height = 400,
            ),
        )
    }
}
