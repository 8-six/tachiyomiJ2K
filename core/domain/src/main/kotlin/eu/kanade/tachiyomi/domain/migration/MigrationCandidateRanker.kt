package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.MediaKind

/**
 * Orders candidates by title and author. As in J2K, only the title decides who is eligible: a source that credits
 * another author, or the artist, must not hide a matching title.
 */
object MigrationCandidateRanker {
    private const val TITLE_WEIGHT = 0.8
    private const val AUTHOR_WEIGHT = 0.2
    private const val MIN_TITLE_SCORE = 0.4

    fun rank(
        queryTitle: String,
        queryAuthor: String?,
        kind: MediaKind,
        candidates: List<MigrationCandidate>,
        minTitleScore: Double = MIN_TITLE_SCORE,
    ): List<ScoredMigrationCandidate> {
        val normalizedQuery = MigrationTitleNormalizer.normalizeTitle(queryTitle)
        val scored =
            candidates
                .asSequence()
                .filter { it.kind == kind }
                .mapNotNull { candidate ->
                    val titleScore = titleScore(normalizedQuery, candidate)

                    if (titleScore < minTitleScore) {
                        null
                    } else {
                        ScoredMigrationCandidate(
                            candidate = candidate,
                            score = score(titleScore, queryAuthor, candidate),
                        )
                    }
                }

        val ranked =
            scored
                .sortedWith(
                    compareByDescending<ScoredMigrationCandidate> { it.score }
                        .thenBy { MigrationTitleNormalizer.normalizeTitle(it.candidate.title) }
                        .thenBy { it.candidate.key.sourceId }
                        .thenBy { it.candidate.key.path },
                )

        return ranked.toList()
    }

    fun best(
        queryTitle: String,
        queryAuthor: String?,
        kind: MediaKind,
        candidates: List<MigrationCandidate>,
    ): ScoredMigrationCandidate? =
        rank(
            queryTitle = queryTitle,
            queryAuthor = queryAuthor,
            kind = kind,
            candidates = candidates,
        ).firstOrNull()

    private fun titleScore(
        normalizedQueryTitle: String,
        candidate: MigrationCandidate,
    ): Double =
        MigrationTitleNormalizer.similarity(
            left = normalizedQueryTitle,
            right = MigrationTitleNormalizer.normalizeTitle(candidate.title),
        )

    private fun score(
        titleScore: Double,
        queryAuthor: String?,
        candidate: MigrationCandidate,
    ): Double {
        val queryTokens = MigrationTitleNormalizer.normalizeAuthorTokens(queryAuthor)
        val candidateTokens = MigrationTitleNormalizer.normalizeAuthorTokens(candidate.author)

        if (queryTokens.isEmpty() || candidateTokens.isEmpty()) {
            return titleScore
        }

        val shared = queryTokens.intersect(candidateTokens).size
        val union = queryTokens.union(candidateTokens).size
        val authorScore = shared.toDouble() / union

        return TITLE_WEIGHT * titleScore + AUTHOR_WEIGHT * authorScore
    }
}
