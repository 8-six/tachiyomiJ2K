package eu.kanade.tachiyomi.feature.more.screens

import android.content.ClipboardManager
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.feature.more.MoreLinks
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.AboutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class AboutContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val info =
        AboutInfo(
            versionName = "1.8.0",
            buildType = "debug",
            buildTime = "2026-12-18 10:00",
            commitSha = "e510dc5f1a2b3c4d",
        )

    @Test
    fun `helpful translation links open the translation guide`() {
        val opened = mutableListOf<String>()

        setContent(onLinkClick = { url -> opened += url })

        val title = string(R.string.about_helpful_translation_links)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(title))
        composeRule.onNodeWithText(title).assertIsDisplayed().performClick()

        assertEquals(listOf(MoreLinks.HELPFUL_TRANSLATION), opened)
    }

    @Test
    fun `social links row shows every link and opens its page`() {
        val opened = mutableListOf<String>()

        setContent(onLinkClick = { url -> opened += url })

        val links =
            listOf(
                R.string.about_website to MoreLinks.WEBSITE,
                R.string.about_discord to MoreLinks.DISCORD,
                R.string.about_x to MoreLinks.X,
                R.string.about_facebook to MoreLinks.FACEBOOK,
                R.string.about_reddit to MoreLinks.REDDIT,
                R.string.about_github to MoreLinks.REPOSITORY,
                R.string.about_mihon to MoreLinks.MIHON,
            )

        links.forEach { (labelRes, url) ->
            val label = string(labelRes)

            composeRule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription(label))
            composeRule
                .onNodeWithContentDescription(label)
                .assertIsDisplayed()
                .assertHeightIsEqualTo(CONTROL_HEIGHT)
                .assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
                .performClick()

            assertEquals(url, opened.last())
        }

        assertEquals(links.map { it.second }, opened)
    }

    @Test
    fun `social links shrink with the compact density and keep their touch target`() {
        setContent(density = ThemeDensity.COMPACT)

        val label = string(R.string.about_website)
        val control = TachiSpacing.forDensity(ThemeDensity.COMPACT).control

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription(label))
        composeRule
            .onNodeWithContentDescription(label)
            .assertIsDisplayed()
            .assertHeightIsEqualTo(control)
            .assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
    }

    @Test
    fun `tapping the version copies the build debug info`() {
        setContent()

        val title = string(R.string.about_version)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(title))
        composeRule.onNodeWithText(title).performClick()
        composeRule.waitForIdle()

        val clipboard = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)
        val copied =
            clipboard.primaryClip
                ?.getItemAt(0)
                ?.text
                ?.toString()

        assertTrue(copied != null && copied.contains("Version: 1.8.0 (debug)"))
        assertTrue(copied != null && copied.contains("Commit: e510dc5f1a2b3c4d"))
        assertTrue(copied != null && copied.contains("Build time: 2026-12-18 10:00"))
    }

    private fun setContent(
        onLinkClick: (String) -> Unit = {},
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
    ) {
        composeRule.setContent {
            TachiTheme(density = density, dynamicColor = false) {
                AboutContent(
                    info = info,
                    onLinkClick = onLinkClick,
                    onCheckForUpdates = {},
                    onLicensesClick = {},
                    onBack = {},
                )
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)

    private companion object {
        val CONTROL_HEIGHT = TachiSpacing.forDensity(ThemeDensity.COMFORTABLE).control
    }
}
