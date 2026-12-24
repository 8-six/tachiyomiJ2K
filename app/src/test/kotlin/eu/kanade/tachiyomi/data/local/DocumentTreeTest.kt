package eu.kanade.tachiyomi.data.local

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.data.download.FakeDocumentsProvider
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

private const val AUTHORITY = "org.example.local"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DocumentTreeTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val application = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `a document deleted by another app opens as missing`() {
        val provider = FakeDocumentsProvider(context = application, root = folder.root, authority = AUTHORITY)

        provider.isForgetful = true
        ShadowContentResolver.registerProviderInternal(AUTHORITY, provider)

        val tree =
            DocumentTree(
                resolver = application.contentResolver,
                tree = provider.treeUri(),
                cache = DocumentTreeCache(application),
            )

        assertNull(tree.open("doc-1").use { input -> input })
    }
}
