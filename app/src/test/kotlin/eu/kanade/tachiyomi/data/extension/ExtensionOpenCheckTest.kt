package eu.kanade.tachiyomi.data.extension

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class ExtensionOpenCheckTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preferences =
        Preferences(
            AndroidPreferenceStore(context.getSharedPreferences("open-check", Context.MODE_PRIVATE)),
            PreferenceDefaults(),
        )
    private val start = TimeUnit.DAYS.toMillis(100)
    private var reads = 0

    @Test
    fun `the repositories are read at most every six hours and a failed read is tried again`() =
        runTest {
            check(now = start) { throw IOException("no network") }
            check(now = start) { false }
            check(now = start) { true }
            check(now = start + TimeUnit.HOURS.toMillis(5)) { true }

            assertEquals(3, reads)
            assertEquals(start, preferences.lastExtCheck().get())

            check(now = start + TimeUnit.HOURS.toMillis(6)) { true }

            assertEquals(4, reads)
        }

    @Suppress("RedundantSuspendModifier") // It suspends: detekt misses the internal function of the main source set.
    private suspend fun check(
        now: Long,
        result: () -> Boolean,
    ) {
        checkExtensionsIfDue(preferences = preferences, now = now) {
            reads += 1
            result()
        }
    }
}
