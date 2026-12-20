package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The main page, its search, General, Appearance and Library in each look the settings have to work in. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = TALL, fontScale = 0.85f)
class SettingsSectionsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `main light`() = capture(Look.LIGHT) { Main(it) }

    @Test
    fun `main dark`() = capture(Look.DARK) { Main(it) }

    @Test
    fun `main amoled`() = capture(Look.AMOLED) { Main(it) }

    @Test
    fun `main font scale 1_3`() = capture(Look.LIGHT, fontScale = 1.3f) { Main(it) }

    @Test
    fun `main font scale 2`() = capture(Look.LIGHT, fontScale = 2f) { Main(it) }

    @Test
    @Config(qualifiers = "pt-rBR-$TALL", fontScale = 0.85f)
    fun `main portuguese`() = capture(Look.LIGHT) { Main(it) }

    @Test
    fun `main without icons dark`() = capture(Look.DARK) { Main(it.copy(isSettingsIconsVisible = false)) }

    @Test
    fun `search light`() = capture(Look.LIGHT) { Main(it.copy(isSearchOpen = true, searchQuery = "theme")) }

    @Test
    @Config(qualifiers = "pt-rBR-$TALL", fontScale = 0.85f)
    fun `search portuguese dark`() = capture(Look.DARK) { Main(it.copy(isSearchOpen = true, searchQuery = "tema")) }

    @Test
    fun `general light`() = capture(Look.LIGHT) { General(it) }

    @Test
    fun `general dark`() = capture(Look.DARK) { General(it) }

    @Test
    fun `general amoled`() = capture(Look.AMOLED) { General(it) }

    @Test
    fun `general font scale 1_3`() = capture(Look.LIGHT, fontScale = 1.3f) { General(it) }

    @Test
    fun `general font scale 2`() = capture(Look.LIGHT, fontScale = 2f) { General(it) }

    @Test
    @Config(qualifiers = "pt-rBR-$TALL", fontScale = 0.85f)
    fun `general portuguese`() = capture(Look.LIGHT) { General(it) }

    @Test
    fun `appearance light`() = capture(Look.LIGHT) { Appearance(it) }

    @Test
    fun `appearance dark`() = capture(Look.DARK) { Appearance(it) }

    @Test
    fun `appearance amoled`() = capture(Look.AMOLED) { Appearance(it) }

    @Test
    fun `appearance font scale 1_3`() = capture(Look.LIGHT, fontScale = 1.3f) { Appearance(it) }

    @Test
    fun `appearance font scale 2`() = capture(Look.LIGHT, fontScale = 2f) { Appearance(it) }

    @Test
    @Config(qualifiers = "pt-rBR-$TALL", fontScale = 0.85f)
    fun `appearance portuguese`() = capture(Look.LIGHT) { Appearance(it) }

    @Test
    fun `library light`() = capture(Look.LIGHT) { Library(it) }

    @Test
    fun `library dark`() = capture(Look.DARK) { Library(it) }

    @Test
    fun `library font scale 1_3`() = capture(Look.LIGHT, fontScale = 1.3f) { Library(it) }

    @Test
    @Config(qualifiers = "pt-rBR-$TALL", fontScale = 0.85f)
    fun `library portuguese`() = capture(Look.LIGHT) { Library(it) }

    private fun capture(
        look: Look,
        fontScale: Float = 1f,
        content: @Composable (SettingsUiState) -> Unit,
    ) {
        val state =
            SettingsUiState(
                lightTheme = Themes.DEFAULT,
                darkTheme = Themes.TOKYO_NIGHT,
                nightMode = if (look == Look.LIGHT) ThemeNightMode.FOLLOW_SYSTEM else ThemeNightMode.DARK,
                isAmoled = look == Look.AMOLED,
                dateFormat = "yyyy-MM-dd",
                isBackToStart = false,
                dateSampleMillis = SAMPLE_MILLIS,
                modifiedKeys =
                    setOfNotNull(
                        SettingsItems.backToStart.key,
                        SettingsItems.dateFormat.key,
                        SettingsItems.darkTheme.key,
                        SettingsItems.followSystemTheme.key.takeIf { look != Look.LIGHT },
                        SettingsItems.amoled.key.takeIf { look == Look.AMOLED },
                    ),
            )

        composeRule.setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                TachiTheme(darkTheme = look != Look.LIGHT, dynamicColor = false, amoled = look == Look.AMOLED) {
                    content(state)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }

    private enum class Look { LIGHT, DARK, AMOLED }
}

// Tall enough to show a whole section at the normal font size.
private const val TALL = "w452dp-h1600dp-450dpi"
private const val SAMPLE_MILLIS = 1_797_508_800_000L

@Composable
private fun Main(state: SettingsUiState) {
    SettingsMainContent(state = state, onEvent = {}, onSectionSelect = { _, _ -> }, onBack = {})
}

@Composable
private fun General(state: SettingsUiState) {
    SettingsGeneralContent(state = state, onEvent = {}, onBack = {})
}

@Composable
private fun Library(state: SettingsUiState) {
    SettingsLibraryContent(
        state =
            state.copy(
                library =
                    SettingsLibraryState(
                        isRemovingArticles = true,
                        updateCategoriesExcluded = setOf("2"),
                        categories =
                            listOf(
                                SettingsLibraryCategory(id = 1, name = "Reading"),
                                SettingsLibraryCategory(id = 2, name = "Dropped", isSubcategory = true),
                                SettingsLibraryCategory(id = 3, name = "Light novels", isNovel = true),
                            ),
                    ),
                modifiedKeys = setOf(SettingsItems.removeArticles.key, SettingsItems.updateCategories.key),
            ),
        onEvent = {},
        onBack = {},
    )
}

@Composable
private fun Appearance(state: SettingsUiState) {
    SettingsAppearanceContent(state = state, onEvent = {}, onBack = {})
}
