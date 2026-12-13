package eu.kanade.tachiyomi.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Cold and warm startup. Run on a real device: `./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest`. */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    /** Process not running: the full cold start. */
    @Test
    fun startupCold() {
        startup(StartupMode.COLD)
    }

    /** Process alive, activity recreated. */
    @Test
    fun startupWarm() {
        startup(StartupMode.WARM)
    }

    private fun startup(mode: StartupMode) {
        rule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = CompilationMode.Partial(BaselineProfileMode.UseIfAvailable),
            startupMode = mode,
            iterations = ITERATIONS,
            setupBlock = { pressHome() },
        ) {
            startActivityAndWait()
        }
    }

    private companion object {
        const val ITERATIONS = 10
    }
}
