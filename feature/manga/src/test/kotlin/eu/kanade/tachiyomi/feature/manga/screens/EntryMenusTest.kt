package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The menus of the work page's bar, each in a window of its own. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EntryMenusTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val work =
        EntryUiState(
            isLoading = false,
            title = "Blue Period",
            kind = MediaKind.MANGA,
            isFavorite = true,
            header = sampleHeader(),
            chapters =
                listOf(
                    EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 0),
                    EntryChapterRow(path = "/1", title = "Chapter 1", isRead = true, position = 0),
                ),
            downloads = mapOf("/1" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED)),
        )

    @Test
    fun more() {
        capture(button = "More options")
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-night-450dpi", fontScale = 0.85f)
    fun morePtBrDark() {
        capture(button = "Mais opções", darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun trackingPtBr() {
        capture(button = "Mais opções", entry = "Rastreamento")
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun downloadPtBr() {
        capture(button = "Baixar")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun removeDownloadsFontScale() {
        capture(button = "Download", entry = "Remove downloads")
    }

    // Clicks without a touch: the ripple would be drawn at a random moment of the capture.
    private fun capture(
        button: String,
        entry: String? = null,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                EntryContent(state = work, actions = EntryActions(tracking = EntryTracking()))
            }
        }

        composeRule
            .onAllNodesWithContentDescription(button)
            .onLast()
            .performSemanticsAction(SemanticsActions.OnClick)
        entry?.let { label ->
            composeRule
                .onNode(hasText(label) and hasAnyAncestor(isPopup()))
                .performSemanticsAction(SemanticsActions.OnClick)
        }

        composeRule.waitForIdle()
        captureScreenRoboImage()
    }
}
