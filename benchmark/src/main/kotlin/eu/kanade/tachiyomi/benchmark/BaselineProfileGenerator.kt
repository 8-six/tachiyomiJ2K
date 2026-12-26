package eu.kanade.tachiyomi.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    // Only the cold start goes in the startup profile: it decides which classes share the first dex file.
    @Test
    fun startup() {
        rule.collect(packageName = TARGET_PACKAGE, includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
        }
    }

    // One test per journey, so that a journey that fails on a device leaves the others' rules.
    // They need a rooted device with the fixtures of benchmark/generate-profile.sh and seed the library themselves.
    @Test
    fun tabs() {
        journey { switchTabs() }
    }

    @Test
    fun library() {
        journey { browseLibrary() }
    }

    @Test
    fun manga() {
        journey { readManga() }
    }

    @Test
    fun novel() {
        journey { readNovel() }
    }

    @Test
    fun sources() {
        journey { browseSources() }
    }

    @Test
    fun settings() {
        journey { visitSettings() }
    }

    private fun journey(steps: MacrobenchmarkScope.() -> Unit) {
        rule.collect(
            packageName = TARGET_PACKAGE,
            maxIterations = MAX_ITERATIONS,
            stableIterations = STABLE_ITERATIONS,
        ) {
            seedLibrary()
            steps()
        }
    }

    private companion object {
        const val MAX_ITERATIONS = 3
        const val STABLE_ITERATIONS = 2
    }
}
