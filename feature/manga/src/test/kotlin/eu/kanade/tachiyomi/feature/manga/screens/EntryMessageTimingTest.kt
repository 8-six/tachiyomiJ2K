package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.manga.state.EntryMessage
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EntryMessageTimingTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a failed refresh that offers the site leaves after a few seconds`() {
        val host = SnackbarHostState()
        val events = mutableListOf<EntryWorkEvent>()

        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryMessageEffect(
                    message = EntryMessage.RefreshFailed(reason = "HTTP error 503", hasWebView = true),
                    host = host,
                    onWorkEvent = { events += it },
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(5_000)

        assertNotNull(host.currentSnackbarData)

        composeRule.mainClock.advanceTimeBy(2_000)

        assertNull(host.currentSnackbarData)
        assertEquals(listOf<EntryWorkEvent>(EntryWorkEvent.MessageShown), events)
    }
}
