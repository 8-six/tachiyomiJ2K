package eu.kanade.tachiyomi.feature.library.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.components.previewEntry
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The library beside the narrow rail on a phone held in landscape. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w704dp-h360dp-land-xhdpi")
class LibraryLandscapeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a row holds three covers`() {
        show(LibraryLayout.COMFORTABLE_GRID)

        val tops = (0 until ROW).map { index -> topOf(Titles[index]) }

        assertEquals(1, tops.distinct().size)
        // The next row starts below the screen.
        composeRule.onNodeWithContentDescription("${Titles[ROW]},", substring = true).assertDoesNotExist()
    }

    @Test
    fun libraryLandscape() {
        show(LibraryLayout.COMFORTABLE_GRID)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryLandscapeCompact() {
        show(LibraryLayout.COMPACT_GRID)
        composeRule.onRoot().captureRoboImage()
    }

    private fun topOf(title: String): Dp {
        val cover = composeRule.onNodeWithContentDescription("$title,", substring = true)

        return cover.getUnclippedBoundsInRoot().top
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun show(layout: LibraryLayout) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()
        val entries = Titles.map { title -> previewEntry(title = title, unread = 4).copy(coverUrl = "cover://$title") }

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(dynamicColor = false) {
                    LibraryContent(
                        state =
                            LibraryUiState(
                                isLoading = false,
                                sections = listOf(LibrarySection(key = LibraryGroupKey.All, entries = entries)),
                                display = LibraryDisplaySettings(layout = layout),
                            ),
                        onEvent = {},
                        onEntryClick = {},
                        onImportClick = {},
                        onBrowseClick = {},
                    )
                }
            }
        }
    }

    private companion object {
        const val ROW = 3
        const val COVER_COLOR = 0xFF3F6FB5.toInt()
        val Titles = (1..12).map { number -> "Blue Period $number" }
    }
}
