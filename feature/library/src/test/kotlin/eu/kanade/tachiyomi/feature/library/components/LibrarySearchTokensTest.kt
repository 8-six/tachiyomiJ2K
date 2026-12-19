package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.text.input.TextFieldState
import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySearchTokensTest {
    @Test
    fun `a token on an empty query is typed alone`() {
        val field = TextFieldState()

        field.typeToken("author:")

        assertEquals("author:", field.text.toString())
    }

    @Test
    fun `a token after text follows a space and keeps the cursor at the end`() {
        val field = TextFieldState("solo")

        field.typeToken("-")
        field.typeToken("tag:")

        assertEquals("solo - tag:", field.text.toString())
        assertEquals(field.text.length, field.selection.start)
    }

    @Test
    fun `a token after a space does not add a second one`() {
        val field = TextFieldState("solo ")

        field.typeToken("||")

        assertEquals("solo ||", field.text.toString())
    }
}
