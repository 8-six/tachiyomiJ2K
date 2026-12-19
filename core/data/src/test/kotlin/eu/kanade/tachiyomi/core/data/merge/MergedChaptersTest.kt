package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MergedChaptersTest {
    private val first = WorkKey(sourceId = 2L, path = "/first")
    private val second = WorkKey(sourceId = 3L, path = "/second")

    @Test
    fun `the member checked first owns a number and keeps every scanlator of it`() {
        val merged =
            MergedChapters.merge(
                listOf(
                    MergeMemberChapters(
                        memberKey = second,
                        priority = 1,
                        sourceName = "Second",
                        chapters =
                            listOf(
                                chapter(path = "/s3", number = 3.0),
                                chapter(path = "/s2", number = 2.0),
                                chapter(path = "/s1", number = 1.0),
                            ),
                    ),
                    MergeMemberChapters(
                        memberKey = first,
                        priority = 0,
                        sourceName = "First",
                        chapters =
                            listOf(
                                chapter(path = "/f2a", number = 2.0, scanlator = "Group A"),
                                chapter(path = "/f2b", number = 2.0, scanlator = "Group B"),
                                chapter(path = "/f1", number = 1.0),
                            ),
                    ),
                ),
            )

        assertEquals(
            listOf(
                MergedChapterPath.encode(second, "/s3"),
                MergedChapterPath.encode(first, "/f2a"),
                MergedChapterPath.encode(first, "/f2b"),
                MergedChapterPath.encode(first, "/f1"),
            ),
            merged.map { chapter -> chapter.path },
        )
        assertEquals(listOf("Second", "Group A", "Group B", "First"), merged.map { chapter -> chapter.scanlator })
    }

    @Test
    fun `chapters without a number match by title and come last`() {
        val merged =
            MergedChapters.merge(
                listOf(
                    MergeMemberChapters(
                        memberKey = first,
                        priority = 0,
                        sourceName = null,
                        chapters = listOf(chapter(path = "/extra", title = " Extra ", number = null)),
                    ),
                    MergeMemberChapters(
                        memberKey = second,
                        priority = 1,
                        sourceName = null,
                        chapters =
                            listOf(
                                chapter(path = "/x", title = "extra", number = -1.0),
                                chapter(path = "/1", number = 1.0),
                            ),
                    ),
                ),
            )

        assertEquals(
            listOf(MergedChapterPath.encode(second, "/1"), MergedChapterPath.encode(first, "/extra")),
            merged.map { chapter -> chapter.path },
        )
        assertNull(merged.last().scanlator)
    }

    @Test
    fun `a merged path decodes back to its member and chapter`() {
        val origin = MergedChapterPath.decode(MergedChapterPath.encode(first, "/chapter/1?x=y"))

        assertEquals(MergedChapterPath.Origin(memberKey = first, chapterPath = "/chapter/1?x=y"), origin)
        assertNull(MergedChapterPath.decode("/plain"))
        assertNull(MergedChapterPath.decode("nan\n/a\n/b"))
    }

    private fun chapter(
        path: String,
        number: Double?,
        title: String = "Chapter $path",
        scanlator: String? = null,
    ): SourceChapter = SourceChapter(path = path, title = title, chapterNumber = number, scanlator = scanlator)
}
