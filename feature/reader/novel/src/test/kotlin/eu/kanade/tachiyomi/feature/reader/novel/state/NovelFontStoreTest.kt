package eu.kanade.tachiyomi.feature.reader.novel.state

import android.app.Application
import androidx.core.net.toUri
import eu.kanade.tachiyomi.feature.reader.novel.components.importedFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.RandomAccessFile

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NovelFontStoreTest {
    @get:Rule
    val chosen = TemporaryFolder()

    private val application = RuntimeEnvironment.getApplication() as Application
    private val store = NovelFontStore(application)
    private val folder = File(application.filesDir, "fonts")

    @Test
    fun `a font is copied into the app, listed and deleted`() {
        val source = File(NUNITO).copyTo(File(chosen.root, "Book Face.ttf"))
        val imported = store.import(source.toUri().toString()) as NovelFontImport.Imported

        // The copy keeps working when the chosen document goes away.
        source.delete()

        assertEquals(File(folder, "Book Face.ttf").absolutePath, imported.font.path)
        assertEquals(listOf(imported.font), store.fonts())
        assertNotNull(importedFontFamily(imported.font.path))

        assertTrue(store.delete(imported.font.name))
        assertFalse(store.delete(imported.font.name))
        assertEquals(emptyList<NovelImportedFont>(), store.fonts())
    }

    @Test
    fun `a file that only starts like a font is refused and leaves nothing behind`() {
        val broken = chosen.newFile("Broken.ttf")

        broken.writeBytes(byteArrayOf(0, 1, 0, 0) + ByteArray(512) { 7 })

        assertEquals(NovelFontImport.Failed(NovelFontProblem.NOT_A_FONT), store.import(broken.toUri().toString()))
        assertEquals(emptyList<String>(), folder.list().orEmpty().toList())
    }

    @Test
    fun `a failed import keeps the font of the same name`() {
        val good = File(NUNITO).copyTo(File(chosen.root, "Face.ttf"))

        store.import(good.toUri().toString())
        good.writeText("no font")
        store.import(good.toUri().toString())

        assertNotNull(importedFontFamily(store.fonts().single().path))
    }

    @Test
    fun `a file over the limit is refused and leaves nothing behind`() {
        val huge = chosen.newFile("Huge.ttf")

        RandomAccessFile(huge, "rw").use { file -> file.setLength(NovelFontValidation.MAX_BYTES + 1) }

        assertEquals(NovelFontImport.Failed(NovelFontProblem.TOO_LARGE), store.import(huge.toUri().toString()))
        assertEquals(emptyList<String>(), folder.list().orEmpty().toList())
    }

    @Test
    fun `a missing document cannot be read`() {
        val gone = File(chosen.root, "Gone.ttf")

        assertEquals(NovelFontImport.Failed(NovelFontProblem.UNREADABLE), store.import(gone.toUri().toString()))
    }

    @Test
    fun `a stored font that broke or went missing has no family, so text falls back`() {
        val source = File(NUNITO).copyTo(File(chosen.root, "Face.ttf"))

        store.import(source.toUri().toString())

        val kept = File(store.fonts().single().path)

        kept.writeBytes(kept.readBytes().copyOf(newSize = 64))
        assertNull(importedFontFamily(kept.path))
        assertEquals("Face.ttf", store.fonts().single().name)

        kept.delete()
        assertNull(importedFontFamily(kept.path))
    }

    @Test
    fun `delete only takes a name inside the font folder`() {
        val outside = File(application.filesDir, "keep.ttf").apply { writeText("keep") }

        assertFalse(store.delete("../keep.ttf"))
        assertTrue(outside.isFile)
    }

    private companion object {
        const val NUNITO = "../../../core/designsystem/src/main/res/font/nunito_variable.ttf"
    }
}
