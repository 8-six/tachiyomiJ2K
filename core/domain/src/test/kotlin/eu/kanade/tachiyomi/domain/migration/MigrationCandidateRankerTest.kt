package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationCandidateRankerTest {
    @Test
    fun `accented and punctuated titles normalize to the same text`() {
        val exact = candidate(sourceId = 1, path = "/cafe", title = "Café: Ação!", author = "Ana")
        val other = candidate(sourceId = 2, path = "/other", title = "Outra obra", author = "Ana")

        val ranked =
            MigrationCandidateRanker.rank(
                queryTitle = "cafe acao",
                queryAuthor = null,
                kind = MediaKind.MANGA,
                candidates = listOf(other, exact),
            )

        assertEquals(exact, ranked.first().candidate)
        assertEquals(1.0, ranked.first().score)
    }

    @Test
    fun `a matching author raises a candidate above a different author`() {
        val matching = candidate(sourceId = 1, path = "/matching", title = "Obra X", author = "Ana Silva")
        val different = candidate(sourceId = 2, path = "/different", title = "Obra X", author = "Bruno Costa")

        val ranked =
            MigrationCandidateRanker.rank(
                queryTitle = "Obra X",
                queryAuthor = "Silva, Ana",
                kind = MediaKind.MANGA,
                candidates = listOf(different, matching),
            )

        assertEquals(matching, ranked.first().candidate)
        assertTrue(ranked.first().score > ranked.last().score)
    }

    @Test
    fun `a missing author does not lower the score`() {
        val candidate = candidate(sourceId = 1, path = "/one", title = "Obra X", author = "Bruno Costa")

        val best =
            MigrationCandidateRanker.best(
                queryTitle = "obra x",
                queryAuthor = null,
                kind = MediaKind.MANGA,
                candidates = listOf(candidate),
            )

        assertEquals(1.0, best?.score)
    }

    @Test
    fun `candidates of another media kind are excluded`() {
        val manga = candidate(sourceId = 1, path = "/manga", title = "Obra", author = null, kind = MediaKind.MANGA)
        val novel = candidate(sourceId = 2, path = "/novel", title = "Obra", author = null, kind = MediaKind.NOVEL)

        val ranked =
            MigrationCandidateRanker.rank(
                queryTitle = "Obra",
                queryAuthor = null,
                kind = MediaKind.NOVEL,
                candidates = listOf(manga, novel),
            )

        assertEquals(listOf(novel), ranked.map { it.candidate })
    }

    @Test
    fun `dissimilar titles are filtered out`() {
        val unrelated = candidate(sourceId = 1, path = "/x", title = "Zzzzzz", author = null)

        val best =
            MigrationCandidateRanker.best(
                queryTitle = "Abcdef",
                queryAuthor = null,
                kind = MediaKind.MANGA,
                candidates = listOf(unrelated),
            )

        assertNull(best)
    }

    @Test
    fun `a different author does not hide a title above the threshold`() {
        val credited = candidate(sourceId = 1, path = "/one", title = "Abxyz", author = "Studio Zed")

        val best =
            MigrationCandidateRanker.best(
                queryTitle = "Abcde",
                queryAuthor = "Ana Silva",
                kind = MediaKind.MANGA,
                candidates = listOf(credited),
            )

        assertEquals(credited, best?.candidate)
    }

    @Test
    fun `ties are ordered by key`() {
        val second = candidate(sourceId = 2, path = "/b", title = "Obra", author = null)
        val first = candidate(sourceId = 1, path = "/a", title = "Obra", author = null)

        val ranked =
            MigrationCandidateRanker.rank(
                queryTitle = "Obra",
                queryAuthor = null,
                kind = MediaKind.MANGA,
                candidates = listOf(second, first),
            )

        assertEquals(listOf(first, second), ranked.map { it.candidate })
    }

    private fun candidate(
        sourceId: Long,
        path: String,
        title: String,
        author: String?,
        kind: MediaKind = MediaKind.MANGA,
    ): MigrationCandidate =
        MigrationCandidate(
            key = WorkKey(sourceId = sourceId, path = path),
            title = title,
            author = author,
            kind = kind,
            chapterCount = 3,
        )
}
