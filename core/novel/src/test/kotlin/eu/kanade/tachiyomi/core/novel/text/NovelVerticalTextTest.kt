package eu.kanade.tachiyomi.core.novel.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelVerticalTextTest {
    @Test
    fun kanjiKanaAndHangulAreUpright() {
        val upright =
            listOf(
                0x65E5,
                0x3042,
                0x30A2,
                0xAC00,
                0x1100,
                0x3105,
                0xA000,
                0x1F600,
                0x2600,
            )

        for (codePoint in upright) {
            assertTrue(NovelVerticalText.isUpright(codePoint), "U+" + codePoint.toString(16))
        }
    }

    @Test
    fun latinDigitsAndCyrillicAreNotUpright() {
        val rotated =
            listOf(
                0x0041,
                0x0061,
                0x0031,
                0x0028,
                0x0029,
                0x0416,
                0x03B1,
                0x0100,
            )

        for (codePoint in rotated) {
            assertFalse(NovelVerticalText.isUpright(codePoint), "U+" + codePoint.toString(16))
        }

        assertFalse(NovelVerticalText.isUpright(-1))
        assertFalse(NovelVerticalText.isUpright(0x110000))
    }

    @Test
    fun prolongedSoundMarkAndDashesRotate() {
        val rotated =
            listOf(
                0x30FC,
                0xFF70,
                0x301C,
                0xFF5E,
                0x2014,
                0x2015,
            )

        for (codePoint in rotated) {
            assertFalse(NovelVerticalText.isUpright(codePoint), "U+" + codePoint.toString(16))
        }

        assertEquals('ー', NovelVerticalText.verticalForm('ー'))
    }

    @Test
    fun unmappedFullwidthRotatorsAreNotUpright() {
        val rotated =
            listOf(
                0xFF0D,
                0xFF1C,
                0xFF1D,
                0xFF1E,
                0xFF3B,
                0xFF3D,
                0xFF3F,
                0xFF5C,
                0xFF5F,
                0xFF60,
                0xFF62,
                0xFF63,
            )

        for (codePoint in rotated) {
            assertFalse(NovelVerticalText.isUpright(codePoint), "U+" + codePoint.toString(16))
        }
    }

    @Test
    fun cornerBracketMapsToVerticalFormAndBothAreUpright() {
        assertEquals('\uFE41', NovelVerticalText.verticalForm('\u300C'))
        assertTrue(NovelVerticalText.isUpright(0x300C))
        assertTrue(NovelVerticalText.isUpright(0xFE41))
    }

    @Test
    fun verticalFormsAndTheirSourcesAreUpright() {
        for (codePoint in 0xFE10..0xFE19) {
            assertTrue(NovelVerticalText.isUpright(codePoint), "U+" + codePoint.toString(16))
        }

        for (codePoint in 0xFE30..0xFE4F) {
            assertTrue(NovelVerticalText.isUpright(codePoint), "U+" + codePoint.toString(16))
        }

        val sources =
            intArrayOf(
                0x2025,
                0x2026,
                0x3001,
                0x3002,
                0x3008,
                0x3009,
                0x300A,
                0x300B,
                0x300C,
                0x300D,
                0x300E,
                0x300F,
                0x3010,
                0x3011,
                0x3014,
                0x3015,
                0xFF01,
                0xFF08,
                0xFF09,
                0xFF0C,
                0xFF1A,
                0xFF1B,
                0xFF1F,
                0xFF5B,
                0xFF5D,
            )

        for (codePoint in sources) {
            assertTrue(NovelVerticalText.isUpright(codePoint), "U+" + codePoint.toString(16))
        }

        val symbols =
            intArrayOf(
                0x00A7,
                0x00A9,
                0x00AE,
                0x00B1,
                0x00BC,
                0x00BD,
                0x00BE,
                0x00D7,
                0x00F7,
            )

        for (codePoint in symbols) {
            assertTrue(NovelVerticalText.isUpright(codePoint), "U+" + codePoint.toString(16))
        }
    }

    @Test
    fun verticalFormMapsPunctuationAndBracketsOnly() {
        assertEquals('\uFE11', NovelVerticalText.verticalForm('\u3001'))
        assertEquals('\uFE12', NovelVerticalText.verticalForm('\u3002'))
        assertEquals('\uFE10', NovelVerticalText.verticalForm('\uFF0C'))
        assertEquals('\uFE13', NovelVerticalText.verticalForm('\uFF1A'))
        assertEquals('\uFE14', NovelVerticalText.verticalForm('\uFF1B'))
        assertEquals('\uFE15', NovelVerticalText.verticalForm('\uFF01'))
        assertEquals('\uFE16', NovelVerticalText.verticalForm('\uFF1F'))
        assertEquals('\uFE19', NovelVerticalText.verticalForm('\u2026'))
        assertEquals('\uFE30', NovelVerticalText.verticalForm('\u2025'))
        assertEquals('\uFE41', NovelVerticalText.verticalForm('\u300C'))
        assertEquals('\uFE42', NovelVerticalText.verticalForm('\u300D'))
        assertEquals('\uFE43', NovelVerticalText.verticalForm('\u300E'))
        assertEquals('\uFE44', NovelVerticalText.verticalForm('\u300F'))
        assertEquals('\uFE35', NovelVerticalText.verticalForm('\uFF08'))
        assertEquals('\uFE36', NovelVerticalText.verticalForm('\uFF09'))
        assertEquals('\uFE3B', NovelVerticalText.verticalForm('\u3010'))
        assertEquals('\uFE3C', NovelVerticalText.verticalForm('\u3011'))
        assertEquals('\uFE39', NovelVerticalText.verticalForm('\u3014'))
        assertEquals('\uFE3A', NovelVerticalText.verticalForm('\u3015'))
        assertEquals('\uFE3D', NovelVerticalText.verticalForm('\u300A'))
        assertEquals('\uFE3E', NovelVerticalText.verticalForm('\u300B'))
        assertEquals('\uFE3F', NovelVerticalText.verticalForm('\u3008'))
        assertEquals('\uFE40', NovelVerticalText.verticalForm('\u3009'))
        assertEquals('\uFE37', NovelVerticalText.verticalForm('\uFF5B'))
        assertEquals('\uFE38', NovelVerticalText.verticalForm('\uFF5D'))
        assertEquals('A', NovelVerticalText.verticalForm('A'))
        assertEquals('〜', NovelVerticalText.verticalForm('〜'))
    }

    @Test
    fun surrogatePairIdeographIsUprightAndRunCoversBothChars() {
        val text = String(Character.toChars(0x20000))

        assertEquals(2, text.length)
        assertTrue(NovelVerticalText.isUpright(0x20000))
        assertEquals(listOf(0..1), NovelVerticalText.uprightRuns(text))
        assertEquals(listOf(1..2), NovelVerticalText.uprightRuns("a" + text + "b"))
    }

    @Test
    fun uprightRunsOnMixedText() {
        assertEquals(
            listOf(0..1, 7..7),
            NovelVerticalText.uprightRuns("日本Japan語"),
        )
        assertEquals(emptyList<IntRange>(), NovelVerticalText.uprightRuns(""))
        assertEquals(emptyList<IntRange>(), NovelVerticalText.uprightRuns("abc"))
    }

    @Test
    fun mostlyCjkDistinguishesJapaneseFromEnglish() {
        assertTrue(NovelVerticalText.isMostlyCjk("これは日本語のテキストです"))
        assertFalse(NovelVerticalText.isMostlyCjk("This is an English sentence"))
        assertFalse(NovelVerticalText.isMostlyCjk(""))
        assertFalse(NovelVerticalText.isMostlyCjk("12345"))
    }

    @Test
    fun mostlyCjkThresholdIsThirtyPercentOfLetters() {
        assertTrue(NovelVerticalText.isMostlyCjk("日本語abcdefg"))
        assertFalse(NovelVerticalText.isMostlyCjk("日本abcdefgh"))
    }
}
