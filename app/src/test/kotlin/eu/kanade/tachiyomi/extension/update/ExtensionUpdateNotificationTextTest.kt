package eu.kanade.tachiyomi.extension.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.extension.AvailableExtension
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExtensionUpdateNotificationTextTest {
    private val resources = ApplicationProvider.getApplicationContext<Context>().resources

    private fun updates(vararg names: String): List<AvailableExtension> = names.map { availableExtension(it) }

    @Test
    fun `one update names the extension`() {
        assertEquals("Alpha has an update", resources.extensionUpdateSummary(updates("Alpha")))
    }

    @Test
    fun `several updates show the count`() {
        assertEquals("3 extensions have updates", resources.extensionUpdateSummary(updates("A", "B", "C")))
    }

    @Test
    fun `the expanded text lists one name per line`() {
        assertEquals("A\nB", extensionUpdateNames(updates("A", "B")))
    }
}
