package eu.kanade.tachiyomi.feature.settings.state

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkerInfoTextTest {
    @Test
    fun `the copy follows J2K's layout, with a dash for an empty group`() {
        val state =
            WorkerInfoUiState(
                isLoading = false,
                workers =
                    listOf(
                        WorkerInfo(
                            id = "a1",
                            kind = WorkerKind.BACKUP,
                            state = WorkerState.ENQUEUED,
                            tags = listOf("backup_creator"),
                            nextRunMillis = 5L,
                            attempt = 2,
                        ),
                        WorkerInfo(id = "b2", kind = WorkerKind.DOWNLOADS, state = WorkerState.RUNNING),
                    ),
            )

        val text = workerInfoText(state = state, formatTime = { millis -> "t$millis" })

        val expected =
            listOf(
                "Enqueued",
                "Id: a1",
                "Tags:",
                " - backup_creator",
                "State: ENQUEUED",
                "Next scheduled run: t5",
                "Attempt #2",
                "",
                "Finished",
                "-",
                "Running",
                "Id: b2",
                "Tags:",
                "State: RUNNING",
            ).joinToString("\n")

        assertEquals(expected, text)
    }
}
