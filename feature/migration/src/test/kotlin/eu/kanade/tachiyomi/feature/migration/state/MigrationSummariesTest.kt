package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.domain.migration.MigrationConflict
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MigrationSummariesTest {
    @Test
    fun `conflicts identify destination chapters by number and title`() {
        val plan =
            samplePlan(mode = MigrationMode.MOVE).copy(
                conflicts =
                    listOf(
                        MigrationConflict.ExistingChapterState(
                            sourcePaths = listOf("/s1"),
                            destinationPath = "/d1",
                            isSourceRead = true,
                            isDestinationRead = false,
                            isSourceBookmarked = false,
                            isDestinationBookmarked = false,
                            sourcePosition = 5L,
                            destinationPosition = 1L,
                        ),
                        MigrationConflict.ExistingHistory(
                            destinationPath = "/d1",
                            sourceLastRead = 10L,
                            destinationLastRead = 20L,
                            sourceReadDuration = 1L,
                            destinationReadDuration = 2L,
                        ),
                    ),
            )

        val summary = plan.toSummary()

        assertEquals("1", summary.conflicts[0].target)
        assertEquals("Chapter 1", summary.conflicts[1].target)
    }

    @Test
    fun `a conflict chapter with a title and no number uses its title`() {
        val plan =
            samplePlan(mode = MigrationMode.MOVE).let { sample ->
                sample.copy(
                    chapters = sample.chapters.map { chapter -> chapter.copy(title = "Prólogo") },
                    conflicts =
                        listOf(
                            MigrationConflict.ExistingHistory(
                                destinationPath = "/d1",
                                sourceLastRead = 10L,
                                destinationLastRead = 20L,
                                sourceReadDuration = 1L,
                                destinationReadDuration = 2L,
                            ),
                        ),
                )
            }

        assertEquals(
            "Prólogo",
            plan
                .toSummary()
                .conflicts
                .single()
                .target,
        )
    }

    @Test
    fun `a conflict chapter with a blank title falls back to its path`() {
        val plan =
            samplePlan(mode = MigrationMode.MOVE).let { sample ->
                sample.copy(
                    chapters = sample.chapters.map { chapter -> chapter.copy(title = "") },
                    conflicts =
                        listOf(
                            MigrationConflict.ExistingHistory(
                                destinationPath = "/d1",
                                sourceLastRead = 10L,
                                destinationLastRead = 20L,
                                sourceReadDuration = 1L,
                                destinationReadDuration = 2L,
                            ),
                        ),
                )
            }

        assertEquals(
            "/d1",
            plan
                .toSummary()
                .conflicts
                .single()
                .target,
        )
    }

    @Test
    fun `a conflict chapter not in the plan falls back to its path`() {
        val plan =
            samplePlan(mode = MigrationMode.MOVE).copy(
                conflicts =
                    listOf(
                        MigrationConflict.ExistingHistory(
                            destinationPath = "/missing",
                            sourceLastRead = 10L,
                            destinationLastRead = 20L,
                            sourceReadDuration = 1L,
                            destinationReadDuration = 2L,
                        ),
                    ),
            )

        assertEquals(
            "/missing",
            plan
                .toSummary()
                .conflicts
                .single()
                .target,
        )
    }
}
