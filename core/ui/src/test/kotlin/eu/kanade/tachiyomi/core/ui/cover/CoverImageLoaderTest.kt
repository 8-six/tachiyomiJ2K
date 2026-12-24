package eu.kanade.tachiyomi.core.ui.cover

import android.graphics.Bitmap
import coil3.memory.MemoryCache
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CoverImageLoaderTest {
    private val context = RuntimeEnvironment.getApplication()
    private val key = WorkKey(sourceId = 1L, path = "/work")

    @Test
    fun `decoded covers get J2K's share of the app's memory`() {
        val context = RuntimeEnvironment.getApplication()
        val loader = CoverImageLoader.create(context = context, customCovers = { null })
        val expected =
            MemoryCache
                .Builder()
                .maxSizePercent(context, 0.4)
                .build()
                .maxSize

        assertEquals(expected, loader.memoryCache?.maxSize)
    }

    @Test
    fun `a custom cover loads from storage`() =
        runTest {
            val loader = CoverImageLoader.create(context = context, customCovers = { pngBytes() })
            val result = loader.execute(ImageRequest.Builder(context).data(CustomCover(key, revision = 1L)).build())

            assertTrue(result is SuccessResult)
            assertEquals(COVER_SIZE, result.image?.width)
        }

    @Test
    fun `a missing custom cover is an error`() =
        runTest {
            val loader = CoverImageLoader.create(context = context, customCovers = { null })
            val result = loader.execute(ImageRequest.Builder(context).data(CustomCover(key, revision = 1L)).build())

            assertTrue(result is ErrorResult)
        }

    @Test
    fun `a new revision gets its own cache key`() {
        val keyer = CustomCoverKeyer()
        val options = Options(context)

        assertNotEquals(
            keyer.key(CustomCover(key, revision = 1L), options),
            keyer.key(CustomCover(key, revision = 2L), options),
        )
    }

    private fun pngBytes(): ByteArray {
        val bitmap = Bitmap.createBitmap(COVER_SIZE, COVER_SIZE, Bitmap.Config.ARGB_8888)
        val output = ByteArrayOutputStream()

        bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)

        return output.toByteArray()
    }

    private companion object {
        const val COVER_SIZE = 24
        const val PNG_QUALITY = 100
    }
}
