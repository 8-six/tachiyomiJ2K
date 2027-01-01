package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.app.Activity
import android.graphics.Bitmap
import android.view.View
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.state.CutoutBehavior
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class PagesInsetsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var state by mutableStateOf(MangaReaderUiState())
    private lateinit var root: View
    private lateinit var activity: Activity

    @Test
    fun `a strip's images reach the top of the screen under the cutout, with the menu open or closed`() {
        for (isMenuVisible in listOf(false, true)) {
            for (mode in listOf(ReadingMode.WEBTOON, ReadingMode.CONTINUOUS_VERTICAL)) {
                show(mode = mode, isMenuVisible = isMenuVisible)
                dispatch(type = WindowInsetsCompat.Type.displayCutout(), insets = topInset)

                assertEquals("$mode $isMenuVisible", 0f, pageBounds().top, 1f)
            }
        }
    }

    @Test
    fun `a paged reader's pages stand below the cutout unless the setting ignores it`() {
        val tall = MangaReaderSettings(cutoutBehavior = CutoutBehavior.PAD)

        for (mode in listOf(ReadingMode.LEFT_TO_RIGHT, ReadingMode.RIGHT_TO_LEFT, ReadingMode.VERTICAL)) {
            show(mode = mode, settings = tall)
            dispatch(type = WindowInsetsCompat.Type.displayCutout(), insets = topInset)
            assertEquals("$mode", INSET_PIXELS.toFloat(), pageBounds().top, 1f)

            show(mode = mode, settings = tall.copy(cutoutBehavior = CutoutBehavior.IGNORE))
            assertEquals("$mode", 0f, pageBounds().top, 1f)
        }
    }

    @Test
    @Config(qualifiers = "w985dp-h452dp-land-450dpi")
    fun `a strip on its side keeps clear of the cutout unless the setting ignores it`() {
        show(mode = ReadingMode.WEBTOON)
        dispatch(type = WindowInsetsCompat.Type.displayCutout(), insets = Insets.of(INSET_PIXELS, 0, 0, 0))
        assertEquals(INSET_PIXELS.toFloat(), pageBounds().left, 1f)

        show(
            mode = ReadingMode.WEBTOON,
            settings = MangaReaderSettings(landscapeCutoutBehavior = CutoutBehavior.IGNORE),
        )
        assertEquals(0f, pageBounds().left, 1f)
    }

    @Test
    fun `outside fullscreen every mode keeps clear of the status bar`() {
        for (mode in listOf(ReadingMode.WEBTOON, ReadingMode.LEFT_TO_RIGHT)) {
            show(mode = mode, settings = MangaReaderSettings(isFullscreen = false))
            dispatch(type = WindowInsetsCompat.Type.statusBars(), insets = topInset)

            assertEquals("$mode", INSET_PIXELS.toFloat(), pageBounds().top, 1f)
        }
    }

    @Test
    fun `the status bar's icons are light on the strip's black and the app's own under the menu`() {
        show(mode = ReadingMode.WEBTOON, isMenuVisible = true)
        // The app's own choice in a light theme, made outside the reader.
        composeRule.runOnUiThread { iconsController().isAppearanceLightStatusBars = true }

        show(mode = ReadingMode.WEBTOON, isMenuVisible = false)
        assertFalse(hasDarkStatusIcons())

        show(mode = ReadingMode.WEBTOON, isMenuVisible = true)
        assertTrue(hasDarkStatusIcons())
    }

    private fun iconsController(): WindowInsetsControllerCompat =
        WindowCompat.getInsetsController(activity.window, root)

    private fun hasDarkStatusIcons(): Boolean = iconsController().isAppearanceLightStatusBars

    private fun pageBounds(): Rect =
        composeRule.onNodeWithContentDescription("Page 1 of 1").fetchSemanticsNode().boundsInRoot

    private fun dispatch(
        type: Int,
        insets: Insets,
    ) {
        composeRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(
                root,
                WindowInsetsCompat
                    .Builder()
                    .setInsets(type, insets)
                    .setInsetsIgnoringVisibility(type, insets)
                    .build(),
            )
        }

        composeRule.waitForIdle()
    }

    private fun show(
        mode: ReadingMode,
        settings: MangaReaderSettings = MangaReaderSettings(),
        isMenuVisible: Boolean = false,
    ) {
        val image = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888).asImageBitmap()

        state =
            MangaReaderUiState(
                isLoading = false,
                title = "Work",
                chapterTitle = "Chapter",
                pages = listOf("0"),
                pageImages = mapOf(0 to image),
                viewerFlags = mode.flagValue,
                isMenuVisible = isMenuVisible,
                settings = settings,
            )

        if (!::root.isInitialized) setContent()

        composeRule.waitForIdle()
    }

    private fun setContent() {
        composeRule.setContent {
            val view = LocalView.current
            val shownActivity = checkNotNull(LocalActivity.current)

            SideEffect {
                root = view
                activity = shownActivity
            }

            TachiTheme(darkTheme = false, dynamicColor = false) {
                MangaReaderContent(state = state, onEvent = {}, onBack = {})
            }
        }
    }

    private companion object {
        const val INSET_PIXELS = 100
        const val PAGE_WIDTH = 400
        const val PAGE_HEIGHT = 3_000

        val topInset: Insets = Insets.of(0, INSET_PIXELS, 0, 0)
    }
}
