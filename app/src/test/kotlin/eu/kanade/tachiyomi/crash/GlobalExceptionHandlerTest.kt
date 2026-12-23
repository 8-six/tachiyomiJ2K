package eu.kanade.tachiyomi.crash

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class GlobalExceptionHandlerTest {
    private val application = RuntimeEnvironment.getApplication() as Application

    @Test
    fun `a crash opens the crash screen with the trace, then reaches the system handler`() {
        val passedOn = mutableListOf<Throwable>()
        val handler = GlobalExceptionHandler(application) { _, error -> passedOn += error }
        val crash = IllegalStateException("boom")

        handler.uncaughtException(Thread.currentThread(), crash)

        val started = shadowOf(application).nextStartedActivity

        assertEquals(CrashActivity::class.java.name, started.component?.className)
        assertTrue(started.getStringExtra(EXTRA_STACK_TRACE).orEmpty().contains("boom"))
        assertEquals(listOf<Throwable>(crash), passedOn)
    }
}
