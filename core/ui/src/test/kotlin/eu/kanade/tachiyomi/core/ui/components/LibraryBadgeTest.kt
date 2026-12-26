package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.R
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import eu.kanade.tachiyomi.domain.library.LibraryBadge as DomainLibraryBadge

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibraryBadgeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val resources = RuntimeEnvironment.getApplication().resources

    @Test
    fun `count badges show translated semantic descriptions`() {
        val badge =
            DomainLibraryBadge(
                unread = LibraryUnreadBadge.Count(5),
                download = LibraryDownloadBadge.Count(2),
                languageTag = "en",
            )

        show(badge, MediaKind.MANGA)

        composeRule
            .onNodeWithContentDescription(resources.getQuantityString(R.plurals.ui_badge_unread_chapters, 5, 5))
            .assertExists()
        composeRule
            .onNodeWithContentDescription(resources.getQuantityString(R.plurals.ui_badge_downloaded_chapters, 2, 2))
            .assertExists()
        composeRule
            .onNodeWithContentDescription(resources.getString(R.string.ui_badge_language, "EN"))
            .assertExists()
    }

    @Test
    fun `dot and local badges describe their state`() {
        val badge =
            DomainLibraryBadge(
                unread = LibraryUnreadBadge.Dot,
                download = LibraryDownloadBadge.Local,
                languageTag = null,
            )

        show(badge, MediaKind.MANGA)

        composeRule.onNodeWithContentDescription(resources.getString(R.string.ui_badge_unread)).assertExists()
        composeRule.onNodeWithContentDescription(resources.getString(R.string.ui_badge_on_device)).assertExists()
    }

    @Test
    fun `novel works get a novel badge`() {
        val badge =
            DomainLibraryBadge(
                unread = LibraryUnreadBadge.Hidden,
                download = LibraryDownloadBadge.Hidden,
                languageTag = null,
            )

        show(badge, MediaKind.NOVEL)

        composeRule.onNodeWithContentDescription(resources.getString(R.string.ui_badge_novel)).assertExists()
    }

    @Test
    fun `unread count badge uses the J2K primary cover badge color`() {
        var primary = 0
        val badge =
            DomainLibraryBadge(
                unread = LibraryUnreadBadge.Count(5),
                download = LibraryDownloadBadge.Hidden,
                languageTag = null,
            )

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                primary = MaterialTheme.colorScheme.primary.toArgb()
                LibraryBadge(badge = badge, kind = MediaKind.MANGA)
            }
        }

        val description = resources.getQuantityString(R.plurals.ui_badge_unread_chapters, 5, 5)
        val pixels = composeRule.onNodeWithContentDescription(description).captureToImage().toPixelMap()
        val hasPrimaryPixel =
            (0 until pixels.width).any { x ->
                (0 until pixels.height).any { y -> pixels[x, y].toArgb() == primary }
            }

        assertTrue("The unread badge is not filled with the primary color", hasPrimaryPixel)
    }

    @Test
    fun `hidden badges render nothing`() {
        val badge =
            DomainLibraryBadge(
                unread = LibraryUnreadBadge.Hidden,
                download = LibraryDownloadBadge.Hidden,
                languageTag = null,
            )

        show(badge, MediaKind.MANGA)

        composeRule.onNodeWithContentDescription(resources.getString(R.string.ui_badge_unread)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(resources.getString(R.string.ui_badge_on_device)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(resources.getString(R.string.ui_badge_novel)).assertDoesNotExist()
    }

    private fun show(
        badge: DomainLibraryBadge,
        kind: MediaKind,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                LibraryBadge(badge = badge, kind = kind)
            }
        }
    }
}
