package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationApplyReport
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocation
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationRemainingDownloads
import eu.kanade.tachiyomi.domain.migration.MigrationCustomInfo
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationUnmatched
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationSummariesTest {
    private val plan = samplePlan(mode = MigrationMode.MOVE)
    private val source = MigrationSide(key = plan.source.key, title = "Obra", sourceName = "MangaDex")
    private val destination = MigrationSide(key = plan.destination.key, title = "Obra", sourceName = "MangaPlus")

    @Test
    fun `the plan counts what goes along`() {
        val summary = MigrationPlanOutcome.Planned(plan = plan, downloadsLeft = 12).toSummary()

        assertEquals(
            MigrationPlanSummary(readCount = 1, history = 1, categories = 1, downloadsLeft = 12),
            summary,
        )
    }

    @Test
    fun `chapters without a pair go by number, or by title when they have none`() {
        val unmatched = plan.leaving("Chapter 12.5", "Vol. 2 Chapter 33", "Prólogo")

        assertEquals(
            listOf("12.5", "33", "Prólogo"),
            MigrationPlanOutcome.Planned(unmatched).toSummary().unmatched,
        )
    }

    @Test
    fun `the receipt names what moved and warns of what did not`() {
        val receipt =
            migrationReceipt(
                source = source,
                destination = destination,
                plan = plan.leaving("Chapter 3").copy(customInfo = MigrationCustomInfo(title = "Meu título")),
                report =
                    report().copy(
                        downloadRelocation = MigrationDownloadRelocation(reassociated = 2, existing = 1),
                        remainingDownloads = MigrationRemainingDownloads(count = 4, bytes = 2_048L),
                    ),
                trackers = MigrationTrackers.None,
            )

        assertEquals(1, receipt.readCount)
        assertEquals(listOf("Lidos"), receipt.categories)
        assertEquals(listOf(MigrationEditedField.TITLE), receipt.editedFields)
        assertEquals(3, receipt.downloads)
        assertEquals(listOf("3"), receipt.unmatched)
        assertEquals(4, receipt.downloadsLeft)
        assertEquals(2_048L, receipt.downloadsLeftBytes)
        assertTrue(receipt.hasWarnings)
    }

    @Test
    fun `a clean migration has nothing to warn of`() {
        val receipt =
            migrationReceipt(
                source = source,
                destination = destination,
                plan = plan,
                report = report(),
                trackers = MigrationTrackers.None,
            )

        assertFalse(receipt.hasWarnings)
    }

    private fun MigrationPlan.leaving(vararg titles: String): MigrationPlan =
        copy(
            unmatched =
                MigrationUnmatched(
                    sourceChapters = titles.map { title -> "/$title" },
                    history = emptyList(),
                    downloads = emptyList(),
                    sourceChapterTitles = titles.toList(),
                ),
        )

    private fun report(): MigrationApplyReport =
        MigrationApplyReport(
            destination = plan.destination.key,
            writtenChapters = 1,
            writtenHistoryEntries = 1,
            linkedCategories = 1,
            writtenTracking = 0,
            downloads = emptyList(),
        )
}
