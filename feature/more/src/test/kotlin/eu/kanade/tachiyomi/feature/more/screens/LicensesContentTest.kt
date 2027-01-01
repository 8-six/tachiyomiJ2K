package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.github.takahirom.roborazzi.captureRoboImage
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Developer
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.more.state.AboutInfo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LicensesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val apache =
        License(
            name = "Apache License 2.0",
            url = "https://www.apache.org/licenses/LICENSE-2.0",
            spdxId = "Apache-2.0",
            licenseContent = "The text of the Apache license.",
            hash = "apache",
        )

    private val mit =
        License(name = "MIT License", url = "https://opensource.org/licenses/MIT", spdxId = "MIT", hash = "mit")

    private val libraries =
        Libs(
            libraries =
                listOf(
                    library(id = "io.coil-kt.coil3:coil", name = "Coil", version = "3.6.3", license = apache),
                    library(id = "com.squareup.okhttp3:okhttp", name = "OkHttp", version = "5.3.0", license = apache),
                    library(
                        id = "org.jsoup:jsoup",
                        name = "jsoup",
                        version = "1.21.2",
                        license = mit,
                        author = "Jonathan Hedley",
                    ),
                ),
            licenses = setOf(apache, mit),
        )

    @Test
    fun aboutOpensTheLicenses() {
        var opened = 0

        setContent {
            AboutContent(
                info = AboutInfo(versionName = "1.8.0", buildType = "debug", buildTime = null, commitSha = "e510dc5f1"),
                onLinkClick = {},
                onCheckForUpdates = {},
                onLicensesClick = { opened++ },
                onBack = {},
            )
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Open source licenses"))
        composeRule.onNodeWithText("Open source licenses").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun theLicensesListEveryLibraryWithItsLicense() {
        setContent { LicensesContent(libraries = libraries, onBack = {}) }

        composeRule.onNodeWithText("Open source licenses").assertIsDisplayed()
        composeRule.onNodeWithText("OkHttp").assertIsDisplayed()
        composeRule.onNodeWithText("Jonathan Hedley • MIT License").assertIsDisplayed()
    }

    @Test
    fun aTapOnALibraryShowsItsLicense() {
        setContent { LicensesContent(libraries = libraries, onBack = {}) }

        composeRule.onNodeWithText("OkHttp").performClick()
        composeRule.onNodeWithText("The text of the Apache license.").assertIsDisplayed()
        composeRule.onNodeWithText("OK").performClick()
        composeRule.onNodeWithText("The text of the Apache license.").assertDoesNotExist()
    }

    @Test
    fun licensesLight() = capture { LicensesContent(libraries = libraries, onBack = {}) }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun licensesDark() = capture(darkTheme = true) { LicensesContent(libraries = libraries, onBack = {}) }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun licensesPortuguese() = capture { LicensesContent(libraries = libraries, onBack = {}) }

    private fun library(
        id: String,
        name: String,
        version: String,
        license: License,
        author: String? = null,
    ): Library =
        Library(
            uniqueId = id,
            artifactVersion = version,
            name = name,
            description = null,
            website = null,
            developers = listOfNotNull(author?.let { name -> Developer(name = name, organisationUrl = null) }),
            organization = null,
            scm = null,
            licenses = setOf(license),
        )

    private fun setContent(content: @Composable () -> Unit) {
        composeRule.setContent { TachiTheme(darkTheme = false, dynamicColor = false) { content() } }
    }

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent { TachiTheme(darkTheme = darkTheme, dynamicColor = false) { content() } }
        composeRule.onRoot().captureRoboImage()
    }
}
