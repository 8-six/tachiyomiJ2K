package eu.kanade.tachiyomi.core.track.mangaupdates

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MangaUpdatesTextTest {
    @Test
    fun `entities are decoded and tags dropped`() {
        assertEquals(
            """Tom & Jerry's <b> "show" é""",
            MangaUpdatesText.htmlDecode("<i>Tom &amp; Jerry&#039;s</i> &lt;b&gt; &quot;show&quot; &#xE9;"),
        )
    }

    @Test
    fun `line breaks and paragraphs are kept and source newlines collapse`() {
        assertEquals(
            listOf("First line", "Second line", "", "Next paragraph"),
            MangaUpdatesText.htmlDecode("First\n  line<BR>Second line</p><p>Next paragraph</p>").lines(),
        )
    }

    @Test
    fun `unknown and invalid entities are left as they are`() {
        assertEquals("&bogus; &#99999999;", MangaUpdatesText.htmlDecode("&bogus; &#99999999;"))
    }
}
