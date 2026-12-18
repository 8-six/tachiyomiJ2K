package eu.kanade.tachiyomi.ui.updater

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.data.updater.AppDownloadState
import eu.kanade.tachiyomi.data.updater.AppUpdateSource
import eu.kanade.tachiyomi.updater.AppUpdateResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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
            assertFalse(viewModel.checkRunning.value)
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
    fun `a check the user asks for says when nothing is new or GitHub can't be read`() =
        runTest(main.testDispatcher) {
            var result: () -> AppUpdateResult = { AppUpdateResult.NoNewUpdate }
            val viewModel = AppUpdateViewModel(appUpdateCheck(source = AppUpdateSource { result() }), actions)

            viewModel.checkNow()
            assertEquals(AppUpdateNotice.NoNewUpdate, viewModel.notices.first())

            result = { throw IOException("offline") }
            viewModel.checkNow()
            assertEquals(AppUpdateNotice.CheckFailed, viewModel.notices.first())
            assertNull(viewModel.dialog.value)
        }
}
