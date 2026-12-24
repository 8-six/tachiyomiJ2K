package eu.kanade.tachiyomi.core.ui.components

import android.app.Application
import android.content.ActivityNotFoundException
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class ExternalAppsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a link that no app opens says so`() {
        lateinit var links: UriHandler
        val platform =
            object : UriHandler {
                override fun openUri(uri: String) =
                    throw IllegalArgumentException("Can't open $uri.", ActivityNotFoundException())
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides platform) { links = rememberLinkHandler() }
        }

        composeRule.runOnIdle { links.openUri("/chapter/2") }

        assertEquals("No app can open this link", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `a system without a file picker says so`() {
        ApplicationProvider.getApplicationContext<Application>().launchPicker { throw ActivityNotFoundException() }

        assertEquals("No file picker app found", ShadowToast.getTextOfLatestToast())
    }
}
