package eu.kanade.tachiyomi.network

import android.webkit.WebView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.CountDownLatch

@RunWith(RobolectricTestRunner::class)
class ChallengeClientTest {
    @Test
    fun `a renderer that Android ends gives up on the challenge instead of ending the app`() {
        val done = CountDownLatch(1)
        val client = ChallengeClient(url = "https://example.com/", done = done) { false }

        assertTrue(client.onRenderProcessGone(WebView(RuntimeEnvironment.getApplication()), null))
        assertEquals(0L, done.count)
    }
}
