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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class EpubDatesTest {
    @Test
    fun `an ISO date with a zone is read`() {
        assertEquals(1_577_836_800_000L, parseEpubDate("2020-01-01T00:00:00Z"))
        assertEquals(1_577_833_200_000L, parseEpubDate("2020-01-01T00:00:00+01:00"))
    }

    @Test
    fun `an offset without a colon is read`() {
        assertEquals(1_577_833_200_000L, parseEpubDate("2020-01-01T00:00:00+0100"))
    }

    @Test
    fun `a date without a zone counts as UTC`() {
        assertEquals(1_577_836_800_000L, parseEpubDate("2020-01-01T00:00:00"))
        assertEquals(1_577_836_800_000L, parseEpubDate("2020-01-01"))
    }

    @Test
    fun `a year beyond the range of epoch milliseconds is null`() {
        assertNull(parseEpubDate("+999999999-12-31T00:00:00Z"))
        assertNull(parseEpubDate("+999999999-12-31"))
    }

    @Test
    fun `text that is not a date is null`() {
        assertNull(parseEpubDate("last tuesday"))
        assertNull(parseEpubDate(""))
    }
}
