package eu.kanade.tachiyomi.feature.reader.manga.components

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.graphics.createBitmap
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SIDE = 100

@RunWith(RobolectricTestRunner::class)
class PageBackdropTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reader = StandardTestDispatcher()
    private var images by mutableStateOf(emptyMap<Int, ImageBitmap>())
    private lateinit var shown: PageBackdrop
    private var theme = Color.Unspecified

    @Test
    fun `the theme shows before the image and while it is read, then the page's colour`() {
        show()
        assertEquals(theme, shown.color)

        images = mapOf(0 to page(android.graphics.Color.RED))
        composeRule.waitForIdle()
        assertEquals("while its pixels are read", theme, shown.color)

        read()

        assertEquals(Color.Red, shown.color)
        assertEquals(Color.Black, shown.content)
    }

    @Test
    fun `the theme shows behind a chapter's transition`() {
        show(item = 0)

        assertEquals(theme, shown.color)
    }

    @Test
    fun `a page with white margins keeps the plain white`() {
        show()

        images = mapOf(0 to page(android.graphics.Color.WHITE))
        read()

        assertEquals(Color.White, shown.color)
    }

    @Test
    fun `a page whose pixels cannot be read gets the plain white`() {
        show()

        images = mapOf(0 to page(android.graphics.Color.RED, isHardware = true))
        read()

        assertEquals(Color.White, shown.color)
    }

    private fun read() {
        composeRule.waitForIdle()
        reader.scheduler.advanceUntilIdle()
        composeRule.waitForIdle()
    }

    private fun page(
        color: Int,
        isHardware: Boolean = false,
    ): ImageBitmap {
        val bitmap = createBitmap(width = SIDE, height = SIDE).apply { eraseColor(color) }

        return (if (isHardware) bitmap.copy(Bitmap.Config.HARDWARE, false) else bitmap).asImageBitmap()
    }

    private fun show(item: Int = 1) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                theme = MaterialTheme.colorScheme.background
                shown =
                    rememberPageBackdrop(
                        state =
                            MangaReaderUiState(
                                isLoading = false,
                                pages = listOf("1", "2"),
                                pageImages = images,
                                settings = MangaReaderSettings(background = ReaderBackground.SMART_PAGE),
                            ),
                        item = item,
                        reader = reader,
                    )
            }
        }

        composeRule.waitForIdle()
    }
}
