package eu.kanade.tachiyomi.feature.settings.screens

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel
import eu.kanade.tachiyomi.feature.settings.state.ShizukuInstallCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val preferences: Preferences by lazy { newPreferences() }

    @Test
    fun `main screen lists sections and forwards selection and back`() {
        val sections = mutableListOf<SettingsSection>()
        var backs = 0

        show(
            section = SettingsSection.MAIN,
            onSectionSelect = { sections += it },
            onBack = { backs += 1 },
        )

        composeRule.onNodeWithText(string(R.string.settings_general)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_appearance)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_advanced)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_general)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_appearance)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_browse_summary)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_tracking)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_advanced)).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.back)).performClick()

        assertEquals(
            listOf(
                SettingsSection.GENERAL,
                SettingsSection.APPEARANCE,
                SettingsSection.BROWSE,
                SettingsSection.TRACKING,
                SettingsSection.ADVANCED,
            ),
            sections,
        )
        assertEquals(1, backs)
    }

    @Test
    fun `general screen edits starting tab back behavior and language`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        show(section = SettingsSection.GENERAL, viewModel = viewModel)

        composeRule.onNodeWithText(string(R.string.starting_screen)).performClick()
        composeRule.onNode(hasText(string(R.string.recents)) and hasAnyAncestor(isDialog())).performClick()

        assertEquals(-2, viewModel.state.value.startingTab)
        assertEquals(-2, preferences.startingTab().get())
        composeRule.onNodeWithText(string(R.string.recents)).assertExists()

        composeRule.onNodeWithText(string(R.string.back_to_start)).performScrollTo().performClick()

        assertFalse(viewModel.state.value.isBackToStart)
        assertFalse(preferences.backReturnsToStart().get())

        composeRule.onNodeWithText(string(R.string.language)).performScrollTo().performClick()
        composeRule.onNode(hasText(string(R.string.language_english)) and hasAnyAncestor(isDialog())).performClick()

        assertEquals(AppLanguage.ENGLISH, viewModel.state.value.appLanguage)
        assertEquals("en", preferences.appLanguage().get())

        composeRule.onNodeWithText(string(R.string.language)).performScrollTo().performClick()
        composeRule.onNode(hasText(string(R.string.system_default)) and hasAnyAncestor(isDialog())).performClick()

        assertEquals(AppLanguage.SYSTEM, viewModel.state.value.appLanguage)
        assertEquals("", preferences.appLanguage().get())
    }

    @Test
    fun `general screen hides the language restart hint on API 33 and above`() {
        show(section = SettingsSection.GENERAL)

        composeRule.onNodeWithText(string(R.string.language_requires_app_restart)).assertDoesNotExist()
    }

    @Test
    fun `general screen shows the language restart hint below API 33`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsGeneralContent(
                    state = SettingsUiState(),
                    onEvent = {},
                    onBack = {},
                    sdkInt = 32,
                )
            }
        }

        composeRule
            .onNodeWithText(string(R.string.language_requires_app_restart))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `appearance screen edits theme preferences`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        show(section = SettingsSection.APPEARANCE, viewModel = viewModel)

        choose(titleRes = DesignSystemR.string.light_theme, optionRes = DesignSystemR.string.lime_time)
        assertEquals(Themes.LIME.name, preferences.lightTheme().get())

        clickRow(DesignSystemR.string.dark_theme)
        assertOptionAbsent(DesignSystemR.string.yotsuba)
        chooseOption(DesignSystemR.string.tokyo_night)
        assertEquals(Themes.TOKYO_NIGHT.name, preferences.darkTheme().get())

        choose(titleRes = R.string.theme_mode, optionRes = DesignSystemR.string.dark_theme)
        assertEquals(2, preferences.nightMode().get())

        clickRow(R.string.pure_black_dark_mode)
        assertTrue(viewModel.state.value.isAmoled)
        assertTrue(preferences.themeDarkAmoled().get())
    }

    @Test
    fun `appearance screen edits style preferences`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        show(section = SettingsSection.APPEARANCE, viewModel = viewModel)

        choose(titleRes = DesignSystemR.string.color_contrast, optionRes = DesignSystemR.string.contrast_high)
        assertEquals(2, preferences.colorContrast().get())

        choose(titleRes = DesignSystemR.string.corner_style, optionRes = DesignSystemR.string.corners_square)
        assertEquals(2, preferences.cornerStyle().get())

        choose(titleRes = DesignSystemR.string.app_font, optionRes = DesignSystemR.string.font_serif)
        assertEquals(2, preferences.appFont().get())

        choose(titleRes = DesignSystemR.string.ui_density, optionRes = DesignSystemR.string.ui_density_compact)
        assertEquals(2, preferences.uiDensity().get())

        clickRow(DesignSystemR.string.reduce_motion)
        assertTrue(viewModel.state.value.isReduceMotion)
        assertTrue(preferences.reduceMotion().get())
    }

    @Test
    fun `appearance screen normalizes an ineligible stored dark theme`() {
        preferences.darkTheme().set(Themes.YOTSUBA.name)

        show(
            section = SettingsSection.APPEARANCE,
            viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true }),
        )

        composeRule
            .onNodeWithText(string(DesignSystemR.string.a_calmer_you))
            .performScrollTo()
            .assertExists()
    }

    @Test
    fun `appearance screen edits navigation preferences`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        show(section = SettingsSection.APPEARANCE, viewModel = viewModel)

        clickRow(R.string.hide_bottom_nav)
        assertFalse(viewModel.state.value.isBottomNavAutoHideEnabled)
        assertFalse(preferences.hideBottomNavOnScroll().get())

        choose(titleRes = R.string.novels_tab, optionRes = R.string.never)
        assertEquals(PreferenceValues.NOVELS_TAB_NEVER, preferences.novelsTab().get())

        choose(titleRes = R.string.use_side_navigation, optionRes = R.string.always)
        assertEquals(PreferenceValues.SideNavMode.ALWAYS.prefValue, preferences.sideNavMode().get())

        clickRow(R.string.expand_side_navigation)
        assertFalse(viewModel.state.value.isSideNavExpanded)
        assertFalse(preferences.sideNavExpanded().get())

        choose(titleRes = R.string.side_nav_icon_alignment, optionRes = R.string.bottom)
        assertEquals(2, preferences.sideNavIconAlignment().get())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun `portuguese resources are used for settings`() {
        show(section = SettingsSection.MAIN)

        composeRule.onNodeWithText(string(R.string.settings)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_general)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_appearance)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_advanced)).assertIsDisplayed()
    }

    @Test
    fun `advanced section forwards the legacy import action`() {
        var imports = 0

        show(section = SettingsSection.ADVANCED, onImportLegacy = { imports += 1 })

        composeRule.onNodeWithText(string(R.string.settings_import_legacy)).performClick()

        assertEquals(1, imports)
    }

    @Test
    fun `tracking section shows the screen the app passes`() {
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsScreen(
                    section = SettingsSection.TRACKING,
                    viewModel = viewModel,
                    onSectionSelect = {},
                    onImportLegacy = {},
                    onBack = {},
                    tracking = { modifier -> Text(text = "Trackers", modifier = modifier) },
                )
            }
        }

        composeRule.onNodeWithText("Trackers").assertIsDisplayed()
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)

    private fun clickRow(
        @StringRes titleRes: Int,
    ) {
        composeRule.onNodeWithText(string(titleRes)).performScrollTo().performClick()
    }

    private fun choose(
        @StringRes titleRes: Int,
        @StringRes optionRes: Int,
    ) {
        clickRow(titleRes)
        chooseOption(optionRes)
    }

    private fun chooseOption(
        @StringRes optionRes: Int,
    ) {
        val option =
            composeRule.onNode(
                hasText(string(optionRes)) and hasAnyAncestor(isDialog()),
            )

        option.performScrollTo().performClick()
    }

    private fun assertOptionAbsent(
        @StringRes optionRes: Int,
    ) {
        val option =
            composeRule.onNode(
                hasText(string(optionRes)) and hasAnyAncestor(isDialog()),
            )

        option.assertDoesNotExist()
    }

    private fun show(
        section: SettingsSection,
        viewModel: SettingsViewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true }),
        onSectionSelect: (SettingsSection) -> Unit = {},
        onImportLegacy: () -> Unit = {},
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsScreen(
                    section = section,
                    viewModel = viewModel,
                    onSectionSelect = onSectionSelect,
                    onImportLegacy = onImportLegacy,
                    onBack = onBack,
                )
            }
        }
    }

    private fun newPreferences(): Preferences {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-screen-${System.nanoTime()}", Context.MODE_PRIVATE)

        return Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }
}
