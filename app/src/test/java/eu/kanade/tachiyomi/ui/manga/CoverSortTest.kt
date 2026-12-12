package eu.kanade.tachiyomi.ui.manga

import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata.CoverCandidate
import org.junit.Assert.assertEquals
import org.junit.Test

// 8SIX -->
class CoverSortTest {
    private fun cover(
        url: String,
        type: String? = "volume",
        index: String? = null,
        language: String? = null,
    ) = CoverCandidate(url = url, type = type, index = index, language = language)

    private val covers =
        listOf(
            cover("s1", type = "season", index = "1"),
            cover("v10", index = "10", language = "en"),
            cover("other", type = null),
            cover("v2", index = "Vol. 2", language = "ja"),
            cover("vNone"),
            cover("v1.5", index = "1.5", language = "en"),
        )

    @Test
    fun `volume sort orders numbered volumes, then seasons, then the rest`() {
        assertEquals(
            listOf("v1.5", "v2", "v10", "vNone", "s1", "other"),
            CoverSort.VOLUME.sort(covers).map { it.url },
        )
    }

    @Test
    fun `language sort puts wanted languages first, unknown last`() {
        assertEquals(
            listOf("v2", "v1.5", "v10", "vNone", "s1", "other"),
            CoverSort.LANGUAGE.sort(covers, listOf("JA", "en")).map { it.url },
        )
    }

    @Test
    fun `tracker sort keeps the tracker's order`() {
        assertEquals(covers, CoverSort.TRACKER.sort(covers))
    }

    @Test
    fun `numberOf reads the first number`() {
        assertEquals(3.0, CoverSort.numberOf("Vol. 3")!!, 0.0)
        assertEquals(12.5, CoverSort.numberOf("12.5")!!, 0.0)
        assertEquals(null, CoverSort.numberOf("special"))
    }
}
// 8SIX <--
