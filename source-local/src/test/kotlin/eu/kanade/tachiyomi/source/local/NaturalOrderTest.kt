@file:Suppress(
    "BooleanPropertyNaming",
    "CascadingCallWrapping",
    "LongParameterList",
    "MissingUseCall",
    "NamedArguments",
    "ReplaceSafeCallChainWithRun",
    "StringShouldBeRawString",
    "TrimMultilineRawString",
    "UnnamedParameterUse",
    "UseDataClass",
    "MaxLineLength",
) // Fixtures favor short positional calls and literal archive text over detekt style rules; streams are test-local.

package eu.kanade.tachiyomi.source.local

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NaturalOrderTest {
    @Test
    fun `numbers inside names compare by value`() {
        val sorted = listOf("page 10", "page 2", "page 1").sortedWith(NaturalIgnoreCase)

        assertEquals(listOf("page 1", "page 2", "page 10"), sorted)
    }

    @Test
    fun `case does not change the order`() {
        val sorted = listOf("b.png", "A.png", "c.png").sortedWith(NaturalIgnoreCase)

        assertEquals(listOf("A.png", "b.png", "c.png"), sorted)
    }

    @Test
    fun `leading zeros do not change the order`() {
        val sorted = listOf("p010", "p002", "p1").sortedWith(NaturalIgnoreCase)

        assertEquals(listOf("p1", "p002", "p010"), sorted)
    }

    @Test
    fun `a prefix sorts before the longer name`() {
        assertTrue(compareNaturalIgnoreCase("ch", "ch1") < 0)
    }

    @Test
    fun `a digit sorts before punctuation like the J2K comparator`() {
        assertTrue(compareNaturalIgnoreCase("Ch1", "Ch.1") < 0)
        assertTrue(compareNaturalIgnoreCase("Ch.1", "Ch1") > 0)
        assertTrue(compareNaturalIgnoreCase("1", " ") < 0)
    }

    @Test
    fun `huge digit runs do not overflow`() {
        assertTrue(compareNaturalIgnoreCase("p99999999999999999999999", "p100000000000000000000000") < 0)
    }
}
