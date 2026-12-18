package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.ui.graphics.ColorMatrix
import eu.kanade.tachiyomi.feature.reader.manga.state.PageEffects
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageShaderTest {
    @Test
    fun `flags name each effect that is on`() {
        assertEquals(0, PageShader.flags(PageEffects()))
        assertEquals(PageShader.SHARPEN, PageShader.flags(PageEffects(sharpen = 0.5f)))
        assertEquals(
            PageShader.SHARPEN or PageShader.MATRIX,
            PageShader.flags(PageEffects(colorMatrix = ColorMatrix(), sharpen = 0.2f)),
        )
    }

    @Test
    fun `the source holds only the passes that are on, in J2K's order`() {
        val sharpenOnly = PageShader.source(PageShader.SHARPEN)
        val all = PageShader.source(PageShader.SHARPEN or PageShader.MATRIX or PageShader.LUT)

        assertTrue("uniform float amount;" in sharpenOnly)
        assertFalse(PageShader.COLOR_MATRIX in sharpenOnly)
        assertFalse(PageShader.LUT_SIZE in sharpenOnly)
        assertTrue(all.indexOf("mix(8.0, 5.0") < all.indexOf("colorMatrix * u"))
        assertTrue(all.indexOf("colorMatrix * u") < all.indexOf("lut.eval"))
        assertTrue(all.trimEnd().endsWith("return c;\n}"))
    }

    @Test
    fun `a colour matrix becomes a column-major 4x4 matrix and an offset in 0 to 1`() {
        val matrix =
            floatArrayOf(
                1f,
                2f,
                3f,
                4f,
                255f,
                5f,
                6f,
                7f,
                8f,
                0f,
                9f,
                10f,
                11f,
                12f,
                127.5f,
                13f,
                14f,
                15f,
                16f,
                0f,
            )

        val (columns, offset) = PageShader.matrixUniforms(matrix)

        assertArrayEquals(floatArrayOf(1f, 5f, 9f, 13f), columns.copyOfRange(fromIndex = 0, toIndex = 4))
        assertArrayEquals(floatArrayOf(2f, 6f, 10f, 14f), columns.copyOfRange(fromIndex = 4, toIndex = 8))
        assertArrayEquals(floatArrayOf(1f, 0f, 0.5f, 0f), offset)
    }
}
