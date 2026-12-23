package eu.kanade.tachiyomi.feature.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CoverSortTest {
    private val covers =
        listOf(
            cover("plain"),
            cover("season", type = "season", index = "1"),
            cover(url = "ten", type = "volume", index = "10", language = "en"),
            cover(url = "two", type = "volume", index = "Vol. 2", language = "ja"),
            cover("unnumbered", type = "volume", language = "de"),
        )

    @Test
    fun `volumes come by number, then seasons, then the rest`() {
        assertEquals(listOf("two", "ten", "unnumbered", "season", "plain"), urls(CoverSort.VOLUME))
    }

    @Test
    fun `preferred languages come first, then the others by name, then covers without one`() {
        assertEquals(listOf("two", "unnumbered", "ten", "season", "plain"), urls(CoverSort.LANGUAGE, listOf("JA")))
    }

    @Test
    fun `source keeps the services' order`() {
        assertEquals(covers.map { it.url }, urls(CoverSort.SOURCE))
    }

    private fun urls(
        sort: CoverSort,
        languages: List<String> = emptyList(),
    ) = covers.sortedBy(sort, languages).map { it.url }

    private fun cover(
        url: String,
        type: String? = null,
        index: String? = null,
        language: String? = null,
    ) = EntryCoverChoice(url = url, service = "MangaBaka", type = type, index = index, language = language)
}
