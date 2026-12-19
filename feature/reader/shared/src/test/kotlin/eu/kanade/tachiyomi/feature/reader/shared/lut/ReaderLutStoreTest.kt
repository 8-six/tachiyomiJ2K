package eu.kanade.tachiyomi.feature.reader.shared.lut

import android.app.Application
import androidx.core.net.toUri
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReaderLutStoreTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val store = ReaderLutStore(application)
    private val saved = File(application.filesDir, "reader_lut.cube")

    @Test
    fun `a valid LUT is copied into app storage under its file name and loads back`() {
        val imported = store.import(document(name = "teal.cube", text = TEAL_LUT))

        check(imported is ReaderLutImport.Imported) { "expected an import, got $imported" }
        assertEquals("teal.cube", imported.name)
        assertEquals(2, imported.lut.size)
        assertEquals(4, imported.lut.texture.width)
        assertEquals(2, imported.lut.texture.height)
        assertEquals(TEAL_LUT, saved.readText())
        assertEquals(2, store.load()?.size)
    }

    @Test
    fun `an invalid file is rejected and the saved LUT stays`() {
        store.import(document(name = "teal.cube", text = TEAL_LUT))

        val rejected = store.import(document(name = "notes.txt", text = "LUT_1D_SIZE 2"))

        assertEquals(ReaderLutImport.Invalid(CubeLutProblem.NOT_3D), rejected)
        assertEquals(TEAL_LUT, saved.readText())
        assertTrue(!File(application.filesDir, "reader_lut.cube.partial").exists())
    }

    @Test
    fun `a file larger than any LUT is rejected without being parsed`() {
        val huge = ByteArray(16 * 1024 * 1024 + 1) { ' '.code.toByte() }

        assertEquals(ReaderLutImport.Invalid(CubeLutProblem.TOO_LARGE), store.import(document("huge.cube", huge)))
        assertTrue(!saved.exists())
    }

    @Test
    fun `a document that fails to read is unreadable`() {
        val uri = "content://eu.kanade.tachiyomi.test/broken.cube".toUri()
        val broken =
            object : InputStream() {
                override fun read(): Int = throw IOException("The provider went away")
            }

        broken.use { stream -> shadowOf(application.contentResolver).registerInputStream(uri, stream) }

        assertEquals(ReaderLutImport.Invalid(CubeLutProblem.UNREADABLE), store.import(uri.toString()))
    }

    @Test
    fun `nothing loads until a LUT is saved, nor from a damaged copy`() {
        assertNull(store.load())

        saved.writeText("LUT_3D_SIZE 2\n0 0 0\n")

        assertNull(store.load())
    }

    @Test
    fun `the strip texture holds the table's colours`() {
        store.import(document(name = "teal.cube", text = TEAL_LUT))

        val texture = checkNotNull(store.load()).texture
        val pixels = IntArray(texture.width * texture.height)

        texture.readPixels(pixels)

        val expected = (CubeLutParser.parse(TEAL_LUT) as CubeLutResult.Parsed).lut.toStripPixels()

        assertArrayEquals(expected, pixels)
    }

    private fun document(
        name: String,
        text: String,
    ): String = document(name, text.toByteArray())

    private fun document(
        name: String,
        bytes: ByteArray,
    ): String {
        val uri = "content://eu.kanade.tachiyomi.test/documents/$name".toUri()

        shadowOf(application.contentResolver).registerInputStream(uri, ByteArrayInputStream(bytes))

        return uri.toString()
    }

    private companion object {
        // Every input maps towards teal.
        val TEAL_LUT =
            listOf(
                "TITLE Teal",
                "LUT_3D_SIZE 2",
                "0 0.5 0.5",
                "0.2 0.5 0.5",
                "0 0.7 0.5",
                "0.2 0.7 0.5",
                "0 0.5 0.7",
                "0.2 0.5 0.7",
                "0 0.7 0.7",
                "0.2 0.7 0.7",
            ).joinToString(separator = "\n", postfix = "\n")
    }
}
