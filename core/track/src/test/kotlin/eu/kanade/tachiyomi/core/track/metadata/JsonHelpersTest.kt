package eu.kanade.tachiyomi.core.track.metadata

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JsonHelpersTest {
    private val json: JsonObject = Json.parseToJsonElement(fixture()).jsonObject

    @Test
    fun `values of the right type are read`() {
        assertEquals("Title", json.text("text"))
        assertEquals("value", json.obj("object").text("inner"))
        assertEquals(2, json.array("list").size)
        assertEquals(42, json["number"].int())
        assertEquals(9_000_000_000L, json["big"].long())
        assertEquals(8.5, json["decimal"].double())
        assertTrue(json["flag"].bool())
        // A number is also its text, and a numeric text is a number, as the trackers mix them.
        assertEquals("42", json.text("number"))
        assertEquals(7, json["numeric_text"].int())
    }

    @Test
    fun `anything missing, blank or of another type is null, empty or false`() {
        assertNull(json.text("blank"))
        assertNull(json.text("nothing"))
        assertNull(json.text("missing"))
        assertNull(json.text("object"))
        assertNull(json.obj("text"))
        assertNull(json.obj("missing").obj("deeper"))
        assertTrue(json.array("object").isEmpty())
        assertTrue(json.array("missing").isEmpty())
        assertNull(json["text"].int())
        assertNull(json["big"].int())
        assertNull(json["text"].long())
        assertNull(json["nothing"].double())
        assertFalse(json["flag_text"].bool())
        assertFalse(json["missing"].bool())
        assertNull((null as JsonObject?).text("text"))
    }

    private fun fixture(): String =
        checkNotNull(javaClass.getResource("/trackers/metadata/json_helpers.json")).readText()
}
