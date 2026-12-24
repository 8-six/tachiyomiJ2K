package eu.kanade.tachiyomi.data.browse

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.ShapeDrawable
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.SuccessResult
import eu.kanade.tachiyomi.core.ui.cover.CoverImageLoader
import eu.kanade.tachiyomi.extension.update.installedExtension
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ExtensionIconFetcherTest {
    private val context = RuntimeEnvironment.getApplication()
    private val asked = mutableListOf<String>()

    private val loader =
        CoverImageLoader.create(
            context = context,
            customCovers = { null },
            components = { add(ExtensionIconFetcher.Factory(::iconOf)) },
        )

    @Test
    fun `an installed extension's icon comes from its package, once`() {
        val url = extensionIconUrl(pkgName = "org.example.source", versionCode = 3L)

        assertEquals(SuccessResult::class, load(url)::class)
        assertEquals(SuccessResult::class, load(url)::class)
        assertEquals(listOf("org.example.source"), asked)
    }

    @Test
    fun `an extension that is gone has no icon`() {
        assertEquals(ErrorResult::class, load(extensionIconUrl(pkgName = "org.example.gone", versionCode = 1L))::class)
    }

    @Test
    fun `every source of an installed extension has an icon before any repository is read`() {
        val extension = installedExtension("org.example.source").copy(sources = listOf(TestSource(1L), TestSource(2L)))
        val icons = browseSourceIconsOf(extensions = listOf(extension), plugins = emptyList())

        assertEquals(setOf(1L, 2L), icons.keys)
    }

    private fun load(url: String): ImageResult =
        runBlocking { loader.execute(ImageRequest.Builder(context).data(url).build()) }

    private fun iconOf(pkgName: String): Drawable? {
        asked += pkgName

        return if (pkgName == "org.example.source") square() else null
    }

    private fun square(): Drawable {
        val drawable = ShapeDrawable()

        drawable.paint.color = Color.RED
        drawable.intrinsicWidth = SIDE
        drawable.intrinsicHeight = SIDE

        return drawable
    }

    private class TestSource(
        override val id: Long,
    ) : HttpSource() {
        override val name: String = "Fake $id"

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang: String = "en"

        override val language: String = "en"
        override val supportsLatest: Boolean = true
        override val baseUrl: String = "https://example.org"
    }

    private companion object {
        const val SIDE = 48
    }
}
