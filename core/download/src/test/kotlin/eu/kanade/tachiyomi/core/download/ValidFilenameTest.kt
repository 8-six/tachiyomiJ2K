package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ValidFilenameTest {
    @Test
    fun `keeps ordinary names unchanged`() {
        assertEquals("One Piece", validFilename("One Piece"))
    }

    @Test
    fun `trims dots and spaces at both ends`() {
        assertEquals("Chapter 1", validFilename(" .Chapter 1.  "))
    }

    @Test
    fun `empty or only dots and spaces becomes invalid`() {
        assertEquals("(invalid)", validFilename(""))
        assertEquals("(invalid)", validFilename(" ... "))
    }

    @Test
    fun `replaces characters forbidden by vfat`() {
        assertEquals("a_b_c_d_e_f_g_h_i_j", validFilename("a\"b*c/d:e<f>g?h\\i|j"))
    }

    @Test
    fun `replaces control and delete characters`() {
        assertEquals(
            "a_b_c_d",
            validFilename("a\u0000b\u001Fc\u007Fd"),
        )
    }

    @Test
    fun `keeps unicode letters`() {
        assertEquals("Capítulo — 日本語", validFilename("Capítulo — 日本語"))
    }

    @Test
    fun `caps the name at 240 characters`() {
        val longName = "x".repeat(300)

        assertEquals(240, validFilename(longName).length)
    }
}
