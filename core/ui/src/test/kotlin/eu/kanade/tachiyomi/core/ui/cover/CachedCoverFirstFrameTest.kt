package eu.kanade.tachiyomi.core.ui.cover

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.size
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
import coil3.compose.AsyncImage
import coil3.fetch.Fetcher
import coil3.memory.MemoryCache
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import kotlinx.coroutines.awaitCancellation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val COVER = "cover://kept"
private const val TAG = "cover"

/** A cover that flies back is the tile's own, so a tile must draw the picture kept in memory at once. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class CachedCoverFirstFrameTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(DelicateCoilApi::class)
    @Before
    fun keepOnePicture() {
        val context: Context = RuntimeEnvironment.getApplication()
        // Nothing ever loads, so what shows can only come from the memory cache.
        val never = Fetcher.Factory<Uri> { _, _, _ -> Fetcher { awaitCancellation() } }
        val loader =
            ImageLoader
                .Builder(context)
                .components { add(never) }
                .memoryCache { MemoryCache.Builder().maxSizeBytes(MEMORY).build() }
                .build()
        // Decoded for a smaller place than this one, as the header's is beside a two column grid's tile: Coil will
        // load it again, and the kept picture must show meanwhile.
        val bitmap = Bitmap.createBitmap(SIDE / 2, SIDE / 2, Bitmap.Config.ARGB_8888)

        bitmap.eraseColor(Color.RED)
        loader.memoryCache?.set(
            key = MemoryCache.Key(checkNotNull(coverCacheKey(COVER))),
            value = MemoryCache.Value(image = bitmap.asImage(), extras = mapOf("coil#is_sampled" to true)),
        )
        SingletonImageLoader.setUnsafe(loader)
    }

    @OptIn(DelicateCoilApi::class)
    @After
    fun reset() {
        SingletonImageLoader.reset()
    }

    @Test
    fun `a cover with placeholders draws the kept picture at once`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CoverImage(model = COVER, contentDescription = null, modifier = Modifier.size(SIDE.dp).testTag(TAG))
            }
        }

        assertEquals(Color.RED, centre())
    }

    @Test
    fun `a cover without them does too`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                AsyncImage(
                    model = rememberCoverRequest(COVER),
                    contentDescription = null,
                    modifier = Modifier.size(SIDE.dp).testTag(TAG),
                )
            }
        }

        assertEquals(Color.RED, centre())
    }

    private fun centre(): Int {
        val image =
            composeRule
                .onNodeWithTag(TAG)
                .captureToImage()

        return image.asAndroidBitmap().getPixel(SIDE / 2, SIDE / 2)
    }

    private companion object {
        const val SIDE = 100
        const val MEMORY = 10_000_000L
    }
}
