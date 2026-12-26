package eu.kanade.tachiyomi.di

import eu.kanade.tachiyomi.App
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AppGraphScopeTest {
    private val graph = (RuntimeEnvironment.getApplication() as App).graph

    // The covers and the download folder await the first load of the instance the app started.
    @Test
    fun `the app has one extension startup`() {
        assertSame(graph.extensionStartup, graph.extensionStartup)
    }
}
