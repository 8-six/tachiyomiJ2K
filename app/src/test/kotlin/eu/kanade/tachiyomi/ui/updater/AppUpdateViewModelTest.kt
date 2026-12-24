package eu.kanade.tachiyomi.ui.updater

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.data.updater.AppDownloadState
import eu.kanade.tachiyomi.data.updater.AppUpdateSource
import eu.kanade.tachiyomi.feature.more.state.UpdateCheckStatus
import eu.kanade.tachiyomi.updater.AppUpdateRateLimitedException
import eu.kanade.tachiyomi.updater.AppUpdateResult
import eu.kanade.tachiyomi.updater.GithubRelease
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AppUpdateViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension(UnconfinedTestDispatcher())

    private val actions = RecordingAppUpdateActions()

    @Test
    fun `a found update fills the dialog with its version, notes and download`() =
        runTest(main.testDispatcher) {
            val check = appUpdateCheck(source = { newUpdate(notes = "  - Faster library\n") })
            val viewModel = AppUpdateViewModel(check, actions)

            assertNull(viewModel.dialog.value)

            viewModel.checkNow()
            check.onDownload(AppDownloadState.Running(percent = 40))

            assertEquals(
                AppUpdateDialogState(
                    version = "v1.3.0",
                    notes = "- Faster library",
                    isNightly = false,
                    isBeta = false,
                    download = AppDownloadState.Running(percent = 40),
                ),
                viewModel.dialog.value,
            )
            assertEquals(UpdateCheckStatus.IDLE, viewModel.checkStatus.value)
        }

    @Test
    fun `the dialog's buttons start, cancel and install the download, and skip hides it`() =
        runTest(main.testDispatcher) {
            val check = appUpdateCheck(source = { newUpdate() })
            val viewModel = AppUpdateViewModel(check, actions)

            viewModel.checkNow()
            viewModel.onEvent(AppUpdateEvent.DownloadClicked)
            viewModel.onEvent(AppUpdateEvent.CancelClicked)
            viewModel.onEvent(AppUpdateEvent.InstallClicked)
            check.onDownload(AppDownloadState.Ready(File("update.apk")))
            viewModel.onEvent(AppUpdateEvent.InstallClicked)
            viewModel.onEvent(AppUpdateEvent.SkipClicked)

            assertEquals(
                listOf("download https://example.test/tachi-v1.3.0-arm64-v8a.apk", "cancel", "install update.apk"),
                actions.calls,
            )
            assertNull(viewModel.dialog.value)
        }

    @Test
    fun `every check the user asks for ends with an answer on the row`() =
        runTest(main.testDispatcher) {
            var result: suspend () -> AppUpdateResult = { AppUpdateResult.NoNewUpdate }
            val viewModel = AppUpdateViewModel(appUpdateCheck(source = AppUpdateSource { result() }), actions)

            viewModel.checkNow()
            assertEquals(UpdateCheckStatus.UP_TO_DATE, viewModel.checkStatus.value)

            result = { throw IOException("offline") }
            viewModel.checkNow()
            assertEquals(UpdateCheckStatus.FAILED, viewModel.checkStatus.value)

            result = { throw AppUpdateRateLimitedException("GitHub answered HTTP 403") }
            viewModel.checkNow()
            assertEquals(UpdateCheckStatus.RATE_LIMITED, viewModel.checkStatus.value)

            result = { awaitCancellation() }
            viewModel.checkNow()
            assertEquals(UpdateCheckStatus.CHECKING, viewModel.checkStatus.value)
            advanceUntilIdle()
            assertEquals(UpdateCheckStatus.FAILED, viewModel.checkStatus.value)
            assertNull(viewModel.dialog.value)
        }

    @Test
    fun `a nightly is named by its day and commit`() {
        val release =
            GithubRelease(
                version = "tachi-nightly",
                releaseLink = "https://example.test/nightly",
                publishedAt = "2026-12-24T03:00:00Z",
                assets =
                    listOf(
                        GithubRelease
                            .Asset(name = "tachi-nightly-20261224-e510dc5-arm64-v8a.apk", downloadLink = "x"),
                    ),
            )
        val found = AppUpdateResult.NewUpdate(release = release, apkUrl = "x", checksumsUrl = null)

        val state = AppUpdateDialogState.fromUpdate(found, AppDownloadState.Idle)

        assertEquals("2026-12-24 · e510dc5", state?.version)
    }
}
