package eu.kanade.tachiyomi.domain.migration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationChapterNumberParserTest {
    @Test
    fun `chapter markers and accents are recognized`() {
        assertEquals(
            MigrationChapterNumber(whole = 12, fraction = 500),
            MigrationChapterNumberParser.parse("Capítulo 12.5"),
        )
        assertEquals(
            MigrationChapterNumber(whole = 7),
            MigrationChapterNumberParser.parse("Chapter 7"),
        )
    }

    @Test
    fun `volume numbers are ignored`() {
        assertEquals(
            MigrationChapterNumber(whole = 3),
            MigrationChapterNumberParser.parse("Vol. 2 Cap. 3"),
        )
        assertEquals(
            MigrationChapterNumber(whole = 28),
            MigrationChapterNumberParser.parse("Solanin 028 Vol. 2"),
        )
        assertNull(MigrationChapterNumberParser.parse("Volume 1"))
    }

    @Test
    fun `a single number in the title is the chapter number`() {
        assertEquals(
            MigrationChapterNumber(whole = 567),
            MigrationChapterNumberParser.parse("Bleach 567: Down With Snowwhite"),
        )
    }

    @Test
    fun `decimal and special chapter markers are parsed`() {
        assertEquals(
            MigrationChapterNumber(whole = 12, fraction = 970),
            MigrationChapterNumberParser.parse("One Piece 12 special"),
        )
        assertEquals(
            MigrationChapterNumber(whole = 4, fraction = 100),
            MigrationChapterNumberParser.parse("Chapter 4.a"),
        )
        assertEquals(
            MigrationChapterNumber(whole = 4, fraction = 140),
            MigrationChapterNumberParser.parse("Chapter 4nd"),
        )
    }

    @Test
    fun `decimal fractions compare numerically`() {
        val five = MigrationChapterNumberParser.parse("Chapter 12.5")
        val tenHundredths = MigrationChapterNumberParser.parse("Chapter 12.10")
        val two = MigrationChapterNumberParser.parse("Chapter 2")
        val twelve = MigrationChapterNumberParser.parse("Chapter 12")

        checkNotNull(five)
        checkNotNull(tenHundredths)
        checkNotNull(two)
        checkNotNull(twelve)
        assertTrue(tenHundredths < five)
        assertTrue(two < twelve)
    }

    @Test
    fun `titles without numbers return null`() {
        assertNull(MigrationChapterNumberParser.parse("Prologue"))
        assertNull(MigrationChapterNumberParser.parse("Extra"))
    }
}
