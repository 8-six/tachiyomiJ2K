package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageEffectsTest {
    private val lut = ReaderLut(size = 2, texture = ImageBitmap(width = 4, height = 2))

    @Test
    fun `sharpening and the LUT need the shader only where the GPU runs it`() {
        val state =
            MangaReaderUiState(
                settings = MangaReaderSettings(sharpen = 40, isLutEnabled = true, isGrayscale = true),
                lut = lut,
            )

        val gpu = state.pageEffects(isGpuSupported = true)
        val fallback = state.pageEffects(isGpuSupported = false)

        assertTrue(gpu.isShaderNeeded)
        assertEquals(0.4f, gpu.sharpen)
        assertSame(lut, gpu.lut)
        assertFalse(fallback.isShaderNeeded)
        assertNotNull(fallback.colorMatrix)
    }

    @Test
    fun `a turned off or not yet loaded LUT is not applied`() {
        val off = MangaReaderUiState(settings = MangaReaderSettings(isLutEnabled = false), lut = lut)
        val unloaded = MangaReaderUiState(settings = MangaReaderSettings(isLutEnabled = true), lut = null)

        assertNull(off.pageEffects(isGpuSupported = true).lut)
        assertFalse(unloaded.pageEffects(isGpuSupported = true).isShaderNeeded)
    }

    @Test
    fun `no filter at all leaves the pages untouched`() {
        val effects = MangaReaderUiState().pageEffects(isGpuSupported = true)

        assertNull(effects.colorMatrix)
        assertFalse(effects.isShaderNeeded)
    }
}
