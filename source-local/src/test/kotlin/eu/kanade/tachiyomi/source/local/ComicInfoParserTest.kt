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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ComicInfoParserTest {
    private fun parse(xml: String) = ComicInfoParser.parse(xml.toByteArray())

    @Test
    fun `reads title number and translator`() {
        val info =
            parse("<ComicInfo><Title> Pilot </Title><Number>2.5</Number><Translator>Team</Translator></ComicInfo>")

        assertEquals(ComicInfo("Pilot", 2.5f, "Team"), info)
    }

    @Test
    fun `empty or invalid fields are null`() {
        val info = parse("<ComicInfo><Title></Title><Number>abc</Number></ComicInfo>")

        assertEquals(ComicInfo(null, null, null), info)
    }

    @Test
    fun `a document without a root element is refused`() {
        assertNull(parse("<Other><Title>x</Title></Other>"))
        assertNull(parse("not xml"))
    }

    @Test
    fun `an external entity is not resolved`(
        @TempDir directory: File,
    ) {
        val secret = java.io.File(directory, "secret.txt").apply { writeText("TOPSECRET") }
        val xml =
            """<?xml version="1.0"?><!DOCTYPE x [<!ENTITY xxe SYSTEM "file://${secret.absolutePath}">]>
            <ComicInfo><Title>&xxe;</Title></ComicInfo>"""

        val title = parse(xml)?.title

        assertFalse(title.orEmpty().contains("TOPSECRET"))
    }

    @Test
    fun `a document larger than the limit is refused`() {
        val big = "<ComicInfo><Title>" + "a".repeat(LocalLimits.METADATA_BYTES) + "</Title></ComicInfo>"

        assertNull(ComicInfoParser.parse(big.toByteArray()))
    }
}
