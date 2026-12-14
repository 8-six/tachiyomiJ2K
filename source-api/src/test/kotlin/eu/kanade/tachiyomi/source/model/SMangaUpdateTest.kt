package eu.kanade.tachiyomi.source.model

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SMangaUpdateTest {
    @Test
    fun `suspend primary constructor evaluates manga chapters and related`() =
        runTest {
            val manga = SManga.create()
            val chapter = SChapter.create()
            val related = SManga.create()
            val update =
                SMangaUpdate(
                    manga = { manga },
                    chapters = { listOf(chapter) },
                    related = { listOf(related) },
                )

            assertEquals(manga, update.manga())
            assertEquals(listOf(chapter), update.chapters())
            assertEquals(listOf(related), update.related?.invoke())
        }

    @Test
    fun `value constructor exposes eager manga and chapters`() =
        runTest {
            val manga = SManga.create()
            val chapters = listOf(SChapter.create())
            val update = SMangaUpdate(manga = manga, chapters = chapters, related = null)

            assertEquals(manga, update.manga())
            assertEquals(chapters, update.chapters())
            assertNull(update.related)
        }
}
