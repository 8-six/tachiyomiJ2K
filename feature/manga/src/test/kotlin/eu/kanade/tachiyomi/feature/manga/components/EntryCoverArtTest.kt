package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.feature.manga.screens.WithPaintedCovers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class EntryCoverArtTest {
    @get:Rule
    val composeRule = createComposeRule()

    // The setting arrives with the stored work, which is often after the cover is already on screen.
    @Test
    fun `the color is read even when it is asked for after the picture loaded`() {
        val read = mutableListOf<Int?>()
        var isThemed by mutableStateOf(false)

        composeRule.setContent {
            WithPaintedCovers {
                EntryCoverArt(
                    model = "cover://blue",
                    onAccent = { accent: Int? -> read += accent }.takeIf { isThemed },
                    isAccentSource = true,
                )
            }
        }

        composeRule.waitForIdle()
        assertEquals(emptyList<Int?>(), read)

        composeRule.runOnIdle { isThemed = true }
        composeRule.waitForIdle()
        composeRule.waitUntil { read.isNotEmpty() }

        assertTrue("$read", read.single() != null)
    }
}
