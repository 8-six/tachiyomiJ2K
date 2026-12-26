package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemStatus
import eu.kanade.tachiyomi.feature.downloads.state.DownloadStorageUiState
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsFolder
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsSnapshot
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsUiState
import eu.kanade.tachiyomi.feature.downloads.state.withSnapshot
import eu.kanade.tachiyomi.feature.downloads.state.withUsage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class DownloadsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val queue =
        DownloadsUiState(isSwipeTutorialPending = true).withSnapshot(
            DownloadsSnapshot(
                listOf(
                    chapter(number = "1101", status = DownloadItemStatus.DOWNLOADING, downloaded = 7, total = 18),
                    chapter("1102", DownloadItemStatus.QUEUED),
                    chapter(
                        number = "700",
                        status = DownloadItemStatus.QUEUED,
                        workPath = "/naruto",
                        workTitle = "Naruto",
                        sourceId = 2L,
                        sourceName = "Bato.to",
                    ),
                    chapter("1103", DownloadItemStatus.DOWNLOADED),
                ),
            ),
        )

    private val failures =
        DownloadsUiState().withSnapshot(
            DownloadsSnapshot(
                listOf(
                    chapter("1104", DownloadItemStatus.ERROR, error = "HTTP 503: the source is down"),
                    chapter("1105", DownloadItemStatus.ERROR),
                    chapter("1100", DownloadItemStatus.DOWNLOADED),
                ),
            ),
        )

    private val storage =
        DownloadStorageUiState().withUsage(STORAGE_FOLDERS).copy(
            folder = DownloadsFolder(path = "Download/Tachiyomi", isRestartNeeded = true),
            selected = setOf("Bato/Naruto"),
        )

    @Test
    fun queueLight() {
        showQueue(queue)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun queueDark() {
        showQueue(queue, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun queueLargeFont() {
        showQueue(queue)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun queuePortuguese() {
        showQueue(queue)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun queuePaused() {
        showQueue(queue.copy(isPaused = true, isSwipeTutorialPending = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun queueErrors() {
        showQueue(failures)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun queueEmpty() {
        showQueue(DownloadsUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun queueLoadFailed() {
        showQueue(DownloadsUiState(isLoading = false, isLoadFailed = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun storageLight() {
        showStorage(storage)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun storageDark() {
        showStorage(storage, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun storagePortuguese() {
        showStorage(storage)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun storageEmpty() {
        showStorage(DownloadStorageUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun storageEmptyLargeFont() {
        showStorage(DownloadStorageUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-420dpi", fontScale = 1.3f)
    fun storageEmptyLandscapeLargeFont() {
        showStorage(DownloadStorageUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun storageFolderMissing() {
        showStorage(
            DownloadStorageUiState(
                isLoading = false,
                folder = DownloadsFolder(path = "Download/Tachi"),
                isFolderMissing = true,
            ),
        )
        composeRule.onRoot().captureRoboImage()
    }

    private fun showQueue(
        state: DownloadsUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                DownloadsContent(
                    state = state,
                    onEvent = {},
                    onBack = {},
                    onStorageClick = {},
                    onFolderChoose = {},
                )
            }
        }
    }

    private fun showStorage(
        state: DownloadStorageUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                DownloadStorageContent(
                    state = state,
                    onEvent = {},
                    onBack = {},
                    onChangeFolder = {},
                    onRestart = {},
                )
            }
        }
    }
}
