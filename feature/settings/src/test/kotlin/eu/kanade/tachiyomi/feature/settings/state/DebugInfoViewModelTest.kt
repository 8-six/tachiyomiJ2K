package eu.kanade.tachiyomi.feature.settings.state

import android.os.Looper
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class DebugInfoViewModelTest {
    @Test
    fun `the page has no facts until the app read them, then shows them`() {
        val info = DebugInfo(versionName = "0.1.0", buildType = "release", model = "Pixel")
        val read = CompletableDeferred<DebugInfo>()
        var reads = 0
        val viewModel =
            DebugInfoViewModel(
                reader = {
                    reads += 1
                    read.await()
                },
            )

        assertNull(viewModel.state.value.info)

        read.complete(info)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(info, viewModel.state.value.info)
        assertEquals(1, reads)
    }
}
