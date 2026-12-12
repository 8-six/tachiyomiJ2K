package eu.kanade.tachiyomi.ui.reader.gpu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CubeLutTest {
    private fun identity(size: Int): String =
        buildString {
            appendLine("TITLE \"identity\"")
            appendLine("# comment")
            appendLine("LUT_3D_SIZE $size")
            for (b in 0 until size) {
                for (g in 0 until size) {
                    for (r in 0 until size) {
                        val d = (size - 1).toFloat()
                        appendLine("${r / d} ${g / d} ${b / d}")
                    }
                }
            }
        }

    @Test
    fun parsesIdentityTable() {
        val lut = CubeLut.parse(identity(2))
        assertEquals(2, lut.size)
        // The last entry is white
        assertEquals(1f, lut.values[7 * 3], 0f)
        assertEquals(1f, lut.values[7 * 3 + 2], 0f)
    }

    @Test
    fun stripPutsBlueInSquaresRedInColumnsGreenInRows() {
        val pixels = CubeLut.parse(identity(2)).toStripPixels()
        // width 4, height 2: (b=1, g=0, r=1) is at x = 1 * 2 + 1, y = 0: red and blue full
        assertEquals(0xFFFF00FF.toInt(), pixels[3])
        // (b=0, g=1, r=0) at x = 0, y = 1: green full
        assertEquals(0xFF00FF00.toInt(), pixels[4])
    }

    @Test
    fun appliesDomain() {
        val text = "LUT_3D_SIZE 2\nDOMAIN_MIN 0 0 0\nDOMAIN_MAX 2 2 2\n" + List(8) { "2 0 1" }.joinToString("\n")
        val lut = CubeLut.parse(text)
        assertEquals(1f, lut.values[0], 0f)
        assertEquals(0.5f, lut.values[2], 0f)
    }

    @Test
    fun rejectsIncompleteOr1dTables() {
        assertThrows(IllegalArgumentException::class.java) { CubeLut.parse("LUT_3D_SIZE 2\n0 0 0\n") }
        assertThrows(IllegalArgumentException::class.java) { CubeLut.parse("LUT_1D_SIZE 16\n") }
        assertThrows(IllegalArgumentException::class.java) { CubeLut.parse("hello") }
    }
}
