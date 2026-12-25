package eu.kanade.tachiyomi.network

import android.os.Looper
import okhttp3.Request
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class WebViewChallengeSolverTest {
    @Test
    @Config(shadows = [MissingWebView::class])
    fun `a phone without a WebView gives up on the challenge`() {
        assertGivesUp()
    }

    private fun assertGivesUp() {
        val solver = WebViewChallengeSolver(RuntimeEnvironment.getApplication(), timeoutSeconds = SOLVE_SECONDS)
        val request = Request.Builder().url("https://example.com/").build()
        val solved = CompletableFuture.supplyAsync { solver.solve(request, oldClearance = null) }
        val start = System.nanoTime()

        while (!solved.isDone && elapsedSeconds(start) < SOLVE_SECONDS) shadowOf(Looper.getMainLooper()).idle()

        assertTrue("The solver waited for its whole timeout", solved.isDone)
        assertFalse(solved.get())
    }

    private fun elapsedSeconds(start: Long): Long = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - start)

    private companion object {
        const val SOLVE_SECONDS = 5L
    }
}
