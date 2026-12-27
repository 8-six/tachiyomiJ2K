package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.components.migrationNotice
import eu.kanade.tachiyomi.feature.migration.state.MigrationEditedField
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipt
import eu.kanade.tachiyomi.feature.migration.state.MigrationSide
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MigrationReceiptContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val receipt =
        MigrationReceipt(
            source =
                MigrationSide(
                    key = WorkKey(sourceId = 1L, path = "/blue"),
                    title = "Blue Period",
                    sourceName = "MangaDex",
                ),
            destination =
                MigrationSide(
                    key = WorkKey(sourceId = 2L, path = "/blue"),
                    title = "Blue Period",
                    sourceName = "MangaPlus",
                    chapterCount = 52,
                ),
            mode = MigrationMode.MOVE,
            readCount = 40,
            bookmarkCount = 3,
            history = 38,
            categories = listOf("Lendo", "Arte"),
            tracking = 2,
            trackerNames = listOf("AniList", "MyAnimeList"),
            editedFields = listOf(MigrationEditedField.TITLE),
            unmatched = listOf("12.5", "20.5", "33.5", "40.5"),
            downloadsLeft = 12,
            downloadsLeftBytes = 184_000_000L,
        )

    @Test
    fun theButtonsLeadToTheLibraryAndTheWork() {
        var library = 0
        var work = 0

        show(receipt = receipt, onLibraryOpen = { library += 1 }, onDismiss = { work += 1 })
        composeRule.onNodeWithText("Back to library").performClick()
        composeRule.onNodeWithText("Open series").performClick()

        assertEquals(1 to 1, library to work)
    }

    @Test
    fun aCleanCopyWarnsOfNothing() {
        show(
            receipt.copy(mode = MigrationMode.COPY, unmatched = emptyList(), downloadsLeft = 0),
        )

        composeRule.onNodeWithText("Still on MangaDex").assertIsDisplayed()
        composeRule.onNodeWithText("Attention").assertDoesNotExist()
    }

    @Test
    fun theNoticeCountsReadsAndTrackers() {
        composeRule.setContent { Text(migrationNotice(receipt)) }

        composeRule.onNodeWithText("Migrated to MangaPlus\n40 read and 2 trackers came along").assertIsDisplayed()
    }

    @Test
    fun migrationReceiptLight() {
        show(receipt)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun migrationReceiptDark() {
        show(receipt = receipt, isDark = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun migrationReceiptPortuguese() {
        show(receipt)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun migrationReceiptLargeFont() {
        show(receipt)
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        receipt: MigrationReceipt,
        isDark: Boolean = false,
        onLibraryOpen: () -> Unit = {},
        onDismiss: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = isDark, dynamicColor = false) {
                Surface {
                    MigrationReceiptContent(receipt = receipt, onLibraryOpen = onLibraryOpen, onDismiss = onDismiss)
                }
            }
        }
    }
}
