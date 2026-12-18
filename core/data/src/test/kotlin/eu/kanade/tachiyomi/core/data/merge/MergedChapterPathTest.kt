package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MergedChapterPathTest {
    private val member = WorkKey(sourceId = 42L, path = "/manga/1")
    private val merged = WorkKey(sourceId = MERGED_SOURCE_ID, path = "merged:abc")

    @Test
    fun `a merged chapter resolves to its member and own path`() {
        val path = MergedChapterPath.encode(member, "/chapter/7")

        assertEquals(
            MergedChapterPath.Origin(memberKey = member, chapterPath = "/chapter/7"),
            MergedChapterPath.resolve(merged, path),
        )
    }

    @Test
    fun `a plain chapter resolves to itself`() {
        assertEquals(
            MergedChapterPath.Origin(memberKey = member, chapterPath = "/chapter/7"),
            MergedChapterPath.resolve(member, "/chapter/7"),
        )
    }

    @Test
    fun `a path that looks merged under a plain source is left alone`() {
        val path = MergedChapterPath.encode(member, "/chapter/7")

        assertEquals(path, MergedChapterPath.resolve(member, path).chapterPath)
    }

    @Test
    fun `a broken merged path resolves to itself`() {
        assertEquals(merged, MergedChapterPath.resolve(merged, "/no-separator").memberKey)
    }
}
