package eu.kanade.tachiyomi.feature.settings.screens

import android.content.Context
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsLinks
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.components.SETTINGS_CHOICE_TAG
import eu.kanade.tachiyomi.feature.settings.components.SETTINGS_DARK_THEMES_TAG
import eu.kanade.tachiyomi.feature.settings.components.SETTINGS_LIGHT_THEMES_TAG
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val preferences: Preferences by lazy { newPreferences() }

    @Test
    fun `main screen lists sections and forwards selection and back`() {
        val sections = mutableListOf<Pair<SettingsSection, String?>>()
        var backs = 0

        show(
            section = SettingsSection.MAIN,
            onSectionSelect = { section, key -> sections += section to key },
            onBack = { backs += 1 },
        )

        composeRule.onNodeWithText(string(R.string.settings_general)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_appearance)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_reader_summary)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_browse_summary)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_tracking)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_advanced)).performScrollTo().performClick()
        composeRule.onNodeWithContentDescription(string(R.string.back)).performClick()

        assertEquals(
            listOf(
                SettingsSection.GENERAL to null,
                SettingsSection.APPEARANCE to null,
                SettingsSection.READER to null,
                SettingsSection.BROWSE to null,
                SettingsSection.TRACKING to null,
                SettingsSection.ADVANCED to null,
            ),
            sections,
        )
        assertEquals(1, backs)
    }

    @Test
    fun `main screen opens security and about after advanced, as J2K orders them`() {
        val sections = mutableListOf<SettingsSection>()

        show(section = SettingsSection.MAIN, onSectionSelect = { section, _ -> sections += section })

        composeRule.onNodeWithText(string(R.string.settings_security)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.settings_about)).performScrollTo().performClick()

        assertEquals(listOf(SettingsSection.SECURITY, SettingsSection.ABOUT), sections)
    }

    @Test
    fun `main screen opens the help page from its toolbar`() {
        val opened = mutableListOf<String>()
        val handler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                TachiTheme(dynamicColor = false) {
                    SettingsScreen(
                        section = SettingsSection.MAIN,
                        viewModel = newViewModel(),
                        onSectionSelect = { _, _ -> },
                        onImportLegacy = {},
                        onBack = {},
                    )
                }
            }
        }

        composeRule
            .onNodeWithContentDescription(string(R.string.help))
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(listOf(SettingsLinks.HELP), opened)
    }

    @Test
    fun `security page writes hide notification content`() {
        show(section = SettingsSection.SECURITY)

        composeRule.onNodeWithText(string(R.string.hide_notification_content)).performClick()
        composeRule.waitForIdle()

        assertTrue(preferences.hideNotificationContent().get())
    }

    @Test
    fun `about section shows the page the app hands in`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsScreen(
                    section = SettingsSection.ABOUT,
                    viewModel = newViewModel(),
                    onSectionSelect = { _, _ -> },
                    onImportLegacy = {},
                    onBack = {},
                    about = { Text("about page") },
                )
            }
        }

        composeRule.onNodeWithText("about page").assertIsDisplayed()
    }

    @Test
    fun `search finds a row with its breadcrumb and opens it`() {
        val opened = mutableListOf<Pair<SettingsSection, String?>>()

        show(section = SettingsSection.MAIN, onSectionSelect = { section, key -> opened += section to key })

        composeRule.onNodeWithText(string(R.string.search_settings)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("recent series")

        val breadcrumb =
            RuntimeEnvironment
                .getApplication()
                .getString(
                    R.string.search_breadcrumb,
                    string(R.string.settings_general),
                    string(R.string.app_shortcuts),
                )

        composeRule.onNodeWithText(breadcrumb, substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.show_recent_series)).performClick()

        assertEquals(listOf(SettingsSection.GENERAL to SettingsItems.seriesShortcuts.key), opened)
    }

    @Test
    fun `search says when nothing matches and back closes it`() {
        show(section = SettingsSection.MAIN)

        composeRule.onNodeWithText(string(R.string.search_settings)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("zzzz")
        composeRule.onNodeWithText(string(R.string.no_results_found)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(string(R.string.clear)).performClick()
        composeRule.onNodeWithText(string(R.string.no_results_found)).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(string(R.string.back)).performClick()
        composeRule.onNodeWithText(string(R.string.settings_general)).assertIsDisplayed()
    }

    @Test
    fun `general screen edits starting tab back behavior and language`() {
        val viewModel = newViewModel()

        show(section = SettingsSection.GENERAL, viewModel = viewModel)

        choose(titleRes = R.string.starting_screen, optionRes = R.string.recents)
        assertEquals(-2, viewModel.state.value.startingTab)
        assertEquals(-2, preferences.startingTab().get())

        clickRow(R.string.back_to_start)
        assertFalse(viewModel.state.value.isBackToStart)
        assertFalse(preferences.backReturnsToStart().get())

        choose(titleRes = R.string.language, optionRes = R.string.language_english)
        assertEquals(AppLanguage.ENGLISH, viewModel.state.value.appLanguage)
        assertEquals("en", preferences.appLanguage().get())

        choose(titleRes = R.string.language, optionRes = R.string.system_default)
        assertEquals(AppLanguage.SYSTEM, viewModel.state.value.appLanguage)
        assertEquals("", preferences.appLanguage().get())
    }

    @Test
    fun `general screen edits shortcuts and the date format`() {
        val viewModel = newViewModel()

        show(section = SettingsSection.GENERAL, viewModel = viewModel)

        clickRow(R.string.show_recent_series)
        clickRow(R.string.show_recent_sources)
        clickRow(R.string.series_opens_new_chapters)
        assertFalse(preferences.showSeriesInShortcuts().get())
        assertFalse(preferences.showSourcesInShortcuts().get())
        assertFalse(preferences.openChapterInShortcuts().get())

        clickRow(R.string.date_format)
        composeRule.onNode(hasText("yyyy-MM-dd", substring = true) and hasAnyAncestor(isDialog())).performClick()
        assertEquals("yyyy-MM-dd", preferences.dateFormatPreference().get())
    }

    @Test
    fun `manage notifications opens the system page of the app`() {
        show(section = SettingsSection.GENERAL)

        clickRow(R.string.pref_manage_notifications)

        val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity

        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
        assertEquals(
            RuntimeEnvironment.getApplication().packageName,
            intent.getStringExtra(Settings.EXTRA_APP_PACKAGE),
        )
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
                SettingsGeneralContent(state = SettingsUiState(isBelowAndroid13 = true), onEvent = {}, onBack = {})
            }
        }

        composeRule
            .onNodeWithText(string(R.string.language_requires_app_restart))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a changed setting is marked and its default can be restored`() {
        val viewModel = newViewModel()

        show(section = SettingsSection.GENERAL, viewModel = viewModel)

        val title = string(R.string.back_to_start)
        val changed = RuntimeEnvironment.getApplication().getString(R.string.setting_modified_, title)
        val restore =
            RuntimeEnvironment.getApplication().getString(R.string.restore_default_, string(R.string.switch_on))

        composeRule.onNode(hasContentDescription(changed)).assertDoesNotExist()
        composeRule.onNode(hasContentDescription(restore)).assertDoesNotExist()

        clickRow(R.string.back_to_start)

        composeRule.onNode(hasContentDescription(changed), useUnmergedTree = true).assertExists()
        composeRule.onNode(hasContentDescription(restore), useUnmergedTree = true).performClick()

        assertTrue(viewModel.state.value.isBackToStart)
        assertFalse(preferences.backReturnsToStart().isSet())
        composeRule.onNode(hasContentDescription(changed), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a search hit scrolls its row into view`() {
        show(section = SettingsSection.APPEARANCE, highlightKey = SettingsItems.sideNavExpanded.key)

        composeRule.onNodeWithText(string(R.string.expand_side_navigation)).assertIsDisplayed()
    }

    @Test
    fun `appearance pickers set themes and the mode their row stands for`() {
        val viewModel = newViewModel()

        show(section = SettingsSection.APPEARANCE, viewModel = viewModel)

        pickTheme(tag = SETTINGS_LIGHT_THEMES_TAG, theme = Themes.LIME, nameRes = DesignSystemR.string.lime_time)
        assertEquals(Themes.LIME.name, preferences.lightTheme().get())
        // Following the system stays on until it is switched off.
        assertEquals(ThemeNightMode.FOLLOW_SYSTEM, viewModel.state.value.nightMode)

        clickRow(DesignSystemR.string.follow_system_theme)
        // The test runs in light mode, so the app stays light.
        assertEquals(1, preferences.nightMode().get())

        pickTheme(
            tag = SETTINGS_DARK_THEMES_TAG,
            theme = Themes.TOKYO_NIGHT,
            nameRes = DesignSystemR.string.tokyo_night,
        )
        assertEquals(Themes.TOKYO_NIGHT.name, preferences.darkTheme().get())
        assertEquals(2, preferences.nightMode().get())

        clickRow(R.string.pure_black_dark_mode)
        assertTrue(viewModel.state.value.isAmoled)
        assertTrue(preferences.themeDarkAmoled().get())
    }

    @Test
    fun `pure black cannot be changed while the app is always light`() {
        preferences.nightMode().set(1)

        show(section = SettingsSection.APPEARANCE)

        composeRule.onNodeWithText(string(R.string.pure_black_dark_mode)).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `appearance screen edits style preferences`() {
        val viewModel = newViewModel()

        show(section = SettingsSection.APPEARANCE, viewModel = viewModel)

        choose(titleRes = DesignSystemR.string.color_contrast, optionRes = DesignSystemR.string.contrast_high)
        assertEquals(2, preferences.colorContrast().get())

        choose(titleRes = DesignSystemR.string.corner_style, optionRes = DesignSystemR.string.corners_square)
        assertEquals(2, preferences.cornerStyle().get())

        choose(titleRes = DesignSystemR.string.app_font, optionRes = DesignSystemR.string.font_serif)
        assertEquals(2, preferences.appFont().get())

        clickRow(R.string.expanded_toolbar)
        assertFalse(preferences.useLargeToolbar().get())

        choose(titleRes = DesignSystemR.string.ui_density, optionRes = DesignSystemR.string.ui_density_compact)
        assertEquals(2, preferences.uiDensity().get())

        clickRow(DesignSystemR.string.reduce_motion)
        assertTrue(preferences.reduceMotion().get())

        clickRow(R.string.settings_icons)
        assertFalse(preferences.settingsIcons().get())
        assertFalse(viewModel.state.value.isSettingsIconsVisible)
    }

    @Test
    fun `appearance screen edits details page preferences`() {
        show(section = SettingsSection.APPEARANCE)

        clickRow(R.string.theme_buttons_based_on_cover)
        clickRow(R.string.render_description_images)
        clickRow(R.string.show_missing_chapters)

        assertFalse(preferences.themeMangaDetails().get())
        assertFalse(preferences.renderDescriptionImages().get())
        assertFalse(preferences.showChapterMissingWarnings().get())
    }

    @Test
    fun `appearance screen selects the eligible stand-in for a stored dark theme`() {
        preferences.darkTheme().set(Themes.YOTSUBA.name)
        val fallback = checkNotNull(Themes.fromStorage(preferences.darkTheme().defaultValue()))

        show(section = SettingsSection.APPEARANCE)

        composeRule
            .onNode(hasText(string(fallback.darkNameRes)) and hasAnyAncestor(hasTestTag(SETTINGS_DARK_THEMES_TAG)))
            .assertIsSelected()
    }

    @Test
    fun `appearance screen edits navigation preferences`() {
        val viewModel = newViewModel()

        show(section = SettingsSection.APPEARANCE, viewModel = viewModel)

        clickRow(R.string.hide_bottom_nav)
        assertFalse(preferences.hideBottomNavOnScroll().get())

        choose(titleRes = R.string.nav_labels, optionRes = R.string.never)
        assertEquals(2, preferences.navLabels().get())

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
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `portuguese resources are used for settings`() {
        show(section = SettingsSection.MAIN)

        composeRule.onNodeWithText(string(R.string.settings)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_general)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_appearance)).assertIsDisplayed()
        // The main page is taller than this screen since Backup and restore joined it.
        composeRule.onNodeWithText(string(R.string.settings_advanced)).performScrollTo().assertIsDisplayed()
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
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsScreen(
                    section = SettingsSection.TRACKING,
                    viewModel = newViewModel(),
                    onSectionSelect = { _, _ -> },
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

    // A changed row's title ends with J2K's asterisk.
    private fun rowTitle(
        @StringRes titleRes: Int,
    ): SemanticsMatcher = hasText(string(titleRes)) or hasText("${string(titleRes)}\u00A0*")

    private fun clickRow(
        @StringRes titleRes: Int,
    ) {
        composeRule.onNode(rowTitle(titleRes)).performScrollTo().performClick()
    }

    private fun choose(
        @StringRes titleRes: Int,
        @StringRes optionRes: Int,
    ) {
        // A few short options sit on the row's card; longer lists open a dialog.
        val onCard = hasTestTag(SETTINGS_CHOICE_TAG) and hasAnyDescendant(hasText(string(titleRes)))
        val inline = hasText(string(optionRes)) and hasAnyAncestor(onCard)

        if (composeRule.onAllNodes(inline).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNode(inline).performScrollTo().performClick()
        } else {
            clickRow(titleRes)
            composeRule
                .onNode(hasText(string(optionRes)) and hasAnyAncestor(isDialog()))
                .performScrollTo()
                .performClick()
        }
    }

    private fun pickTheme(
        tag: String,
        theme: Themes,
        @StringRes nameRes: Int,
    ) {
        composeRule.onNodeWithTag(tag).performScrollTo().performScrollToKey(theme.name)
        composeRule.onNode(hasText(string(nameRes)) and hasAnyAncestor(hasTestTag(tag))).performClick()
    }

    private fun newViewModel(): SettingsViewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true })

    @Suppress("LongParameterList")
    private fun show(
        section: SettingsSection,
        viewModel: SettingsViewModel = newViewModel(),
        onSectionSelect: (SettingsSection, String?) -> Unit = { _, _ -> },
        onImportLegacy: () -> Unit = {},
        onBack: () -> Unit = {},
        highlightKey: String? = null,
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsScreen(
                    section = section,
                    viewModel = viewModel,
                    onSectionSelect = onSectionSelect,
                    onImportLegacy = onImportLegacy,
                    onBack = onBack,
                    highlightKey = highlightKey,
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
