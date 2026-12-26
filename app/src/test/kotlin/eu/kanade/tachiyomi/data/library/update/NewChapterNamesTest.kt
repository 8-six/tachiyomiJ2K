package eu.kanade.tachiyomi.data.library.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NewChapterNamesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `a title that does not name its number gets it`() {
        val names = names("The Ferry" to 12.0, "Chapter 11" to 11.0, "Route 10" to 1.0, "Notes" to -1.0, "Map" to null)

        assertEquals("Chapter 12: The Ferry, Chapter 11, Chapter 1: Route 10, Notes, Map", names)
    }

    @Test
    fun `past five the first four are named and the rest counted`() {
        val names = names(*Array(6) { index -> "Tale" to index + 0.5 })

        assertEquals(
            "Chapter 0.5: Tale, Chapter 1.5: Tale, Chapter 2.5: Tale, Chapter 3.5: Tale, and 2 more",
            names,
        )
    }

    private fun names(vararg chapters: Pair<String, Double?>): String =
        context.newChapterNames(
            LibraryUpdateNewChapters(
                work = LibraryUpdateWork(key = WorkKey(sourceId = 1L, path = "/a"), title = "A"),
                chapterPaths = chapters.map { "/c" },
                chapterTitles = chapters.map { chapter -> chapter.first },
                chapterNumbers = chapters.map { chapter -> chapter.second },
            ),
        )
}
