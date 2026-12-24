package eu.kanade.tachiyomi.feature.manga.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.Uri
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.manga.screens.WithPaintedCovers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class EntryCoverArtTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var model by mutableStateOf<String?>("cover://red")
    private var work by mutableStateOf("first")

    // The setting arrives with the stored work, which is often after the cover is already on screen.
    @Test
    fun `the color is read even when it is asked for after the picture loaded`() {
        val read = mutableListOf<Int?>()
        var isThemed by mutableStateOf(false)

        composeRule.setContent {
            WithPaintedCovers {
                EntryCoverArt(
                    model = "cover://blue",
                    onAccent = { accent: Int? -> read += accent }.takeIf { isThemed },
                    isAccentSource = true,
                )
            }
        }

        composeRule.waitForIdle()
        assertEquals(emptyList<Int?>(), read)

        composeRule.runOnIdle { isThemed = true }
        composeRule.waitForIdle()
        composeRule.waitUntil { read.isNotEmpty() }

        assertTrue("$read", read.single() != null)
    }

    @OptIn(DelicateCoilApi::class)
    @Test
    fun `a shown picture stays when the next one fails`() {
        showRed()

        model = "cover://missing"
        composeRule.waitForIdle()

        assertEquals(Color.RED, cornerColor())
        SingletonImageLoader.reset()
    }

    @OptIn(DelicateCoilApi::class)
    @Test
    fun `a removed cover shows the placeholder, also once another is asked for`() {
        showRed()

        listOf(null, "cover://missing").forEach { next ->
            model = next
            composeRule.waitForIdle()

            assertNotEquals(Color.RED, cornerColor())
        }

        SingletonImageLoader.reset()
    }

    @OptIn(DelicateCoilApi::class)
    @Test
    fun `another work starts from the placeholder`() {
        showRed()

        work = "second"
        model = "cover://missing"
        composeRule.waitForIdle()

        assertNotEquals(Color.RED, cornerColor())
        SingletonImageLoader.reset()
    }

    @OptIn(DelicateCoilApi::class)
    private fun showRed() {
        SingletonImageLoader.setUnsafe(oneRedCover(RuntimeEnvironment.getApplication()))
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryCoverArt(model = model, work = work, modifier = Modifier.size(100.dp).testTag(ART))
            }
        }

        composeRule.waitUntil { cornerColor() == Color.RED }
    }

    private fun cornerColor(): Int {
        val image =
            composeRule
                .onNodeWithTag(ART)
                .captureToImage()

        return image.asAndroidBitmap().getPixel(1, 1)
    }

    private fun oneRedCover(context: Context): ImageLoader {
        val red =
            Fetcher.Factory<Uri> { uri, _, _ ->
                Fetcher {
                    check(uri.toString() == "cover://red")
                    val bitmap = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)

                    bitmap.eraseColor(Color.RED)
                    val image = bitmap.asImage()

                    ImageFetchResult(image = image, isSampled = false, dataSource = DataSource.MEMORY)
                }
            }

        val builder = ImageLoader.Builder(context).components { add(red) }

        return builder.build()
    }

    private companion object {
        const val ART = "art"
    }
}
