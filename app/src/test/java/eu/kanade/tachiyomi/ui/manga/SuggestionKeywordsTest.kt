package eu.kanade.tachiyomi.ui.manga

import org.junit.Assert.assertEquals
import org.junit.Test

// 8SIX -->
class SuggestionKeywordsTest {
    @Test
    fun fullTitleComesFirstAndSearchesAreCapped() {
        val keywords = MangaDetailsPresenter.suggestionKeywords("One Piece: Episode A", null)
        assertEquals(listOf("One Piece: Episode A", "one", "piece"), keywords)
    }

    @Test
    fun shortWordsNumbersAndBlankTitlesAreSkipped() {
        val keywords = MangaDetailsPresenter.suggestionKeywords("Go 2 to Win", " ")
        assertEquals(listOf("Go 2 to Win", "win"), keywords)
    }
}
// 8SIX <--
