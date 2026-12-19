package eu.kanade.tachiyomi.feature.reader.shared.lut

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class CubeLutParserTest {
    @Test
    fun `an identity table keeps red fastest, then green, then blue`() {
        val lut = parsed(identity(2, """TITLE "Identity"""", "# a comment", "LUT_3D_SIZE 2"))

        assertEquals(2, lut.size)
        assertArrayEquals(floatArrayOf(1f, 0f, 0f), lut.entry(red = 1, green = 0, blue = 0))
        assertArrayEquals(floatArrayOf(0f, 1f, 0f), lut.entry(red = 0, green = 1, blue = 0))
        assertArrayEquals(floatArrayOf(1f, 1f, 1f), lut.entry(red = 1, green = 1, blue = 1))
    }

    @Test
    fun `the strip puts blue in squares, red in columns and green in rows`() {
        val pixels = parsed(identity(2, "LUT_3D_SIZE 2")).toStripPixels()

        // 4 pixels wide (2 squares of 2), 2 rows.
        assertEquals(8, pixels.size)
        assertEquals(0xFF000000.toInt(), pixels[0])
        assertEquals(0xFFFF0000.toInt(), pixels[1])
        assertEquals(0xFF0000FF.toInt(), pixels[2])
        assertEquals(0xFF00FF00.toInt(), pixels[4])
        assertEquals(0xFFFFFFFF.toInt(), pixels[7])
    }

    @Test
    fun `domain and input range lines scale the table to 0 to 1`() {
        val domain = lines("LUT_3D_SIZE 2", "DOMAIN_MIN 0 0 0", "DOMAIN_MAX 2 2 2") + entries(2) { value -> value * 2f }
        val range = lines("LUT_3D_SIZE 2", "LUT_3D_INPUT_RANGE 0 4") + entries(2) { value -> value * 4f }

        assertArrayEquals(floatArrayOf(1f, 1f, 1f), parsed(domain).entry(red = 1, green = 1, blue = 1))
        assertArrayEquals(floatArrayOf(1f, 0f, 0f), parsed(range).entry(red = 1, green = 0, blue = 0))
    }

    @Test
    fun `vendor keywords before the table, blank lines and CRLF endings are accepted`() {
        val text = lines("LUT_IN_VIDEO_RANGE", "LUT_3D_SIZE 2", "") + entries(2)

        assertEquals(2, parsed(text.replace(oldValue = "\n", newValue = CRLF)).size)
    }

    @Test
    fun `the largest supported table parses`() {
        assertEquals(CubeLut.MAX_SIZE, parsed(identity(CubeLut.MAX_SIZE, "LUT_3D_SIZE 64")).size)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "65", "256", "x", "2 2"])
    fun `sizes outside 2 to 64 are rejected`(size: String) {
        assertProblem(CubeLutProblem.UNSUPPORTED_SIZE, lines("LUT_3D_SIZE $size") + entries(2))
    }

    @Test
    fun `1D tables, a missing size and an empty file are not 3D LUTs`() {
        assertProblem(CubeLutProblem.NOT_3D, lines("LUT_1D_SIZE 2", "0 0 0", "1 1 1"))
        assertProblem(CubeLutProblem.NOT_3D, entries(2))
        assertProblem(CubeLutProblem.NOT_3D, "")
        assertProblem(CubeLutProblem.NOT_3D, "<html><body>not a lut</body></html>")
    }

    @Test
    fun `broken table lines are rejected`() {
        assertProblem(CubeLutProblem.BAD_ENTRY, lines("LUT_3D_SIZE 2", "0 0"))
        assertProblem(CubeLutProblem.BAD_ENTRY, lines("LUT_3D_SIZE 2", "0 0 0 0"))
        assertProblem(CubeLutProblem.BAD_ENTRY, lines("LUT_3D_SIZE 2", "0 zero 0"))
        assertProblem(CubeLutProblem.BAD_ENTRY, lines("LUT_3D_SIZE 2", "0 NaN 0"))
        assertProblem(CubeLutProblem.BAD_ENTRY, lines("LUT_3D_SIZE 2", "0 0 0", "EXTRA_WORD"))
    }

    @Test
    fun `a table with too few or too many lines is rejected`() {
        val missingOne = entries(2).lines().drop(1).joinToString(separator = "\n")

        assertProblem(CubeLutProblem.WRONG_ENTRY_COUNT, lines("LUT_3D_SIZE 2") + missingOne)
        assertProblem(CubeLutProblem.WRONG_ENTRY_COUNT, lines("LUT_3D_SIZE 2") + entries(2) + lines("0 0 0"))
    }

    @Test
    fun `broken or empty domains and a second size are rejected`() {
        assertProblem(CubeLutProblem.BAD_HEADER, lines("LUT_3D_SIZE 2", "DOMAIN_MIN 0 0") + entries(2))
        assertProblem(CubeLutProblem.BAD_HEADER, lines("LUT_3D_SIZE 2", "DOMAIN_MAX 1 x 1") + entries(2))
        assertProblem(CubeLutProblem.BAD_HEADER, lines("LUT_3D_SIZE 2", "DOMAIN_MIN 1 1 1") + entries(2))
        assertProblem(CubeLutProblem.BAD_HEADER, lines("LUT_3D_SIZE 2", "LUT_3D_INPUT_RANGE 0") + entries(2))
        assertProblem(CubeLutProblem.BAD_HEADER, lines("LUT_3D_SIZE 2", "LUT_3D_SIZE 2") + entries(2))
    }

    private fun parsed(text: String): CubeLut {
        val result = CubeLutParser.parse(text)

        check(result is CubeLutResult.Parsed) { "expected a LUT, got $result" }

        return result.lut
    }

    private fun assertProblem(
        expected: CubeLutProblem,
        text: String,
    ) {
        assertEquals(CubeLutResult.Invalid(expected), CubeLutParser.parse(text))
    }

    private fun identity(
        size: Int,
        vararg header: String,
    ): String = lines(*header) + entries(size)

    private fun lines(vararg lines: String): String = lines.joinToString(separator = "\n", postfix = "\n")

    // The identity table of size, each value passed through transform.
    private fun entries(
        size: Int,
        transform: (Float) -> Float = { value -> value },
    ): String =
        buildString {
            val step = 1f / (size - 1)

            for (blue in 0 until size) {
                for (green in 0 until size) {
                    for (red in 0 until size) {
                        append(transform(red * step)).append(' ')
                        append(transform(green * step)).append(' ')
                        append(transform(blue * step)).append('\n')
                    }
                }
            }
        }

    private companion object {
        const val CRLF = "\r\n"
    }
}
