package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.MediaKind

object MigrationCandidateRanker {
    private const val TITLE_WEIGHT = 0.8
    private const val AUTHOR_WEIGHT = 0.2
    private const val MIN_SCORE = 0.4

    fun rank(
        queryTitle: String,
        queryAuthor: String?,
        kind: MediaKind,
        candidates: List<MigrationCandidate>,
    ): List<ScoredMigrationCandidate> {
        val normalizedQuery = MigrationTitleNormalizer.normalizeTitle(queryTitle)
        val scored =
            candidates
                .asSequence()
                .filter { it.kind == kind }
                .map { candidate ->
                    ScoredMigrationCandidate(
                        candidate = candidate,
                        score = score(normalizedQuery, queryAuthor, candidate),
                    )
                }

        val ranked =
            scored
                .filter { it.score >= MIN_SCORE }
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

    private fun score(
        normalizedQueryTitle: String,
        queryAuthor: String?,
        candidate: MigrationCandidate,
    ): Double {
        val candidateTitle = MigrationTitleNormalizer.normalizeTitle(candidate.title)
        val titleScore =
            MigrationTitleNormalizer.similarity(
                left = normalizedQueryTitle,
                right = candidateTitle,
            )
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
