package eu.kanade.tachiyomi.feature.library.components

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.cover.CustomCover
import eu.kanade.tachiyomi.domain.library.LibraryBadge
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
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
class LibraryItemsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val withCover =
        previewEntry(title = "Blue Period", unread = 12, downloads = 3).copy(coverUrl = "cover://blue")
    private val withoutCover = previewEntry(title = "A Will Eternal", unread = 1)

    @Test
    fun `grid item reads title author and unread count and opens on click`() {
        var clicks = 0

        show {
            LibraryGridItem(
                entry = withCover,
                layout = LibraryLayout.COMPACT_GRID,
                onClick = { clicks++ },
                modifier = Modifier.width(120.dp),
            )
        }

        composeRule
            .onNodeWithContentDescription("Blue Period, Tsubasa Yamaguchi, 12 unread")
            .performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `a custom cover is loaded instead of the source thumbnail`() {
        val requested = mutableListOf<Any>()
        val custom = withCover.copy(hasCustomCover = true, customCoverRevision = 7L)

        show(onCoverRequest = requested::add) {
            LibraryGridItem(
                entry = custom,
                layout = LibraryLayout.COMPACT_GRID,
                onClick = {},
                modifier = Modifier.width(120.dp),
            )
        }

        composeRule.waitForIdle()

        assertEquals(listOf<Any>(CustomCover(key = custom.key, revision = 7L)), requested.distinct())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `list item reads the unread count in brazilian portuguese`() {
        show {
            LibraryListItem(entry = withoutCover, onClick = {})
        }

        composeRule
            .onNodeWithContentDescription("A Will Eternal, Tsubasa Yamaguchi, 1 não lido")
            .assertContentDescriptionEquals("A Will Eternal, Tsubasa Yamaguchi, 1 não lido")
    }

    @Test
    fun libraryItemsLight() {
        show { ItemShowcase() }
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryItemsDark() {
        show(darkTheme = true) { ItemShowcase() }
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 2f)
    fun libraryItemsFontScale20() {
        show { ItemShowcase() }
        composeRule.onRoot().captureRoboImage()
    }

    @Composable
    private fun ItemShowcase() {
        val badged =
            withoutCover.copy(
                badge =
                    LibraryBadge(
                        unread = LibraryUnreadBadge.Dot,
                        download = LibraryDownloadBadge.Local,
                        languageTag = "en",
                    ),
            )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.padding(4.dp)) {
                LibraryGridItem(
                    entry = withCover,
                    layout = LibraryLayout.COMPACT_GRID,
                    onClick = {},
                    isAuthorShown = true,
                    modifier = Modifier.width(118.dp),
                )
                LibraryGridItem(
                    entry = withCover,
                    layout = LibraryLayout.COMFORTABLE_GRID,
                    onClick = {},
                    isAuthorShown = true,
                    modifier = Modifier.width(118.dp),
                )
                LibraryGridItem(
                    entry = badged,
                    layout = LibraryLayout.COVER_ONLY_GRID,
                    onClick = {},
                    modifier = Modifier.width(118.dp),
                )
            }

            LibraryListItem(entry = withCover, onClick = {})
            LibraryListItem(entry = badged, onClick = {})
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        darkTheme: Boolean = false,
        onCoverRequest: (Any) -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides
                    AsyncImagePreviewHandler { request ->
                        onCoverRequest(request.data)
                        cover
                    },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        content()
                    }
                }
            }
        }
    }

    private companion object {
        const val COVER_COLOR = 0xFF3F6FB5.toInt()
    }
}
