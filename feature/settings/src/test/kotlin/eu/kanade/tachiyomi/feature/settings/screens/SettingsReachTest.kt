package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsItem
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsSecurityState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** No setting may get lost: each one keeps its key in the index, and its section shows the row when search opens it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SettingsReachTest {
    @get:Rule
    val composeRule = createComposeRule()

    // Every row that depends on another setting shows.
    private val state =
        SettingsUiState(
            paletteStyle = ThemePaletteStyle.TONAL_SPOT,
            library =
                SettingsLibraryState(
                    isWebhookEnabled = true,
                    categories = listOf(SettingsLibraryCategory(id = 1, name = "Reading", isSubcategory = true)),
                ),
            browse = SettingsBrowseState(hasSavedMigrationSources = true, hasSearchHistory = true),
            downloads =
                SettingsDownloadState(
                    toggles = mapOf(SettingsDownloadToggle.DOWNLOAD_NEW to true),
                    choices = mapOf(SettingsDownloadChoice.REMOVE_AFTER_READ to 0),
                ),
            backup = SettingsBackupState(choices = mapOf(SettingsBackupChoice.INTERVAL to 24)),
            security = SettingsSecurityState(isAppLockEnabled = true),
        )

    @Test
    fun `every setting from before the sections were regrouped is still indexed`() {
        val before = KEYS_BEFORE.split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()

        // The one theme picker writes, marks and restores the dark theme under the light theme's key.
        assertEquals(emptySet<String>(), before - "dark_theme" - SettingsItems.all.map { item -> item.key }.toSet())
    }

    @Test
    fun `appearance shows every row search opens`() = assertRowsShow(SettingsSection.APPEARANCE)

    @Test
    fun `library shows every row search opens`() = assertRowsShow(SettingsSection.LIBRARY)

    @Test
    fun `recents shows every row search opens`() = assertRowsShow(SettingsSection.RECENTS)

    @Test
    fun `sources shows every row search opens`() = assertRowsShow(SettingsSection.SOURCES)

    @Test
    fun `downloads shows every row search opens`() = assertRowsShow(SettingsSection.DOWNLOADS)

    @Test
    fun `storage shows every row search opens`() = assertRowsShow(SettingsSection.STORAGE)

    @Test
    fun `backup shows every row search opens`() = assertRowsShow(SettingsSection.BACKUP)

    @Test
    fun `security shows every row search opens`() = assertRowsShow(SettingsSection.SECURITY)

    @Test
    fun `the update section shows every about row search opens`() = assertRowsShow(SettingsSection.ABOUT)

    private fun assertRowsShow(section: SettingsSection) {
        val items = SettingsItems.all.filter { item -> item.section == section }
        var highlighted by mutableStateOf(items.first())

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                key(highlighted) { Page(section = section, highlightKey = highlighted.key) }
            }
        }

        val hidden =
            items.filterNot { item ->
                highlighted = item
                composeRule.waitForIdle()

                isShown(item)
            }

        assertEquals(emptyList<String>(), hidden.map { item -> item.key })
    }

    // A group header can carry the same words as a row, so any displayed match counts.
    private fun isShown(item: SettingsItem): Boolean {
        val title = RuntimeEnvironment.getApplication().getString(item.titleRes)
        val matches = composeRule.onAllNodes(hasText(title))

        return matches.fetchSemanticsNodes().indices.any { index -> matches[index].isDisplayed() }
    }

    @Composable
    private fun Page(
        section: SettingsSection,
        highlightKey: String,
    ) {
        when (section) {
            SettingsSection.APPEARANCE -> {
                SettingsAppearanceContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.LIBRARY -> {
                SettingsLibraryContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.RECENTS -> {
                SettingsRecentsContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.SOURCES -> {
                SettingsSourcesContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.DOWNLOADS -> {
                SettingsDownloadsContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.STORAGE -> {
                SettingsStorageContent(
                    state = state,
                    advanced = SettingsAdvancedUiState(),
                    onEvent = {},
                    onAdvancedEvent = {},
                    onBack = {},
                    highlightKey = highlightKey,
                )
            }

            SettingsSection.BACKUP -> {
                SettingsBackupContent(
                    state = state,
                    backup = SettingsBackupUiState(),
                    onEvent = {},
                    onAction = {},
                    onBack = {},
                    highlightKey = highlightKey,
                )
            }

            SettingsSection.SECURITY -> {
                SettingsSecurityContent(state = state, onEvent = {}, onBack = {}, highlightKey = highlightKey)
            }

            SettingsSection.ABOUT -> {
                SettingsAppUpdateContent(state = state, onEvent = {}, highlightKey = highlightKey)
            }

            SettingsSection.MAIN, SettingsSection.READER, SettingsSection.TRACKING, SettingsSection.ADVANCED -> {
                error("The rows of $section did not move")
            }
        }
    }
}

// The index as it was with J2K's sections (General, Browse and Downloads apart).
private const val KEYS_BEFORE = """
    starting_tab back_to_start pref_manage_notifications show_series_shortcuts show_sources_shortcuts
    open_chapter_shortcuts app_date_format app_language light_theme dark_theme night_mode
    pref_theme_dark_amoled_key ui_color_contrast ui_palette_style ui_color_spec ui_corner_style
    ui_app_font use_large_toolbar ui_density ui_reduce_motion ui_animation_speed ui_display_scale
    ui_floating_nav_bar ui_settings_icons theme_manga_details render_description_images
    show_chapter_missing_warnings hide_bottom_nav_on_scroll ui_nav_labels novels_tab
    pref_side_nav_icon_alignment side_nav_mode side_nav_expanded remove_articles chapter_name_format
    auto_reread smart_scanlator_merge show_library_search_suggestions mark_duplicate_read_chapter_read
    find_duplicates edit_categories include_subcategory_manga default_category
    pref_library_update_interval_key library_update_restriction library_update_manga_restriction
    library_update_categories refresh_covers_too webhook_enabled __PRIVATE_webhook_url
    extension_installer hide_notification_content import_legacy_database should_auto_update
    check_for_nightly check_for_betas pref_default_reading_mode_key pref_double_tap_anim_speed
    pref_enable_transitions_key reader_bottom_buttons pref_default_orientation_type_key
    pref_reader_theme_key fullscreen pref_keep_screen_on_key reader_hdr reader_lut_file
    pref_show_page_number_key landscape_cutout_behavior pref_reader_flash pref_reader_flash_duration
    pref_reader_flash_interval pref_reader_flash_color pref_reader_auto_scroll_speed
    pref_reader_auto_flip_interval pref_reader_automation_duration skip_read skip_filtered skip_dupe
    always_show_chapter_transition reader_navigation_mode_pager reader_tapping_inverted
    pref_image_scale_type_key pager_cutout_behavior landscape_zoom pref_zoom_start_key crop_borders
    navigate_pan page_layout automatic_splits_page invert_double_pages reader_navigation_mode_webtoon
    reader_tapping_inverted_webtoon reader_hide_threshold crop_borders_webtoon webtoon_side_padding
    webtoon_page_layout webtoon_invert_double_pages webtoon_enable_zoom_out webtoon_page_gap
    webtoon_disable_zoom reader_volume_keys reader_volume_keys_inverted reader_vertical_seekbar_modes
    reader_vertical_seekbar_height_percent reader_vertical_seekbar_dock_left preload_size
    reader_long_tap create_folder_per_manga novel_reading_mode novel_page_animation novel_keep_screen_on
    novel_theme novel_font novel_text_size_sp novel_line_height_tenths novel_letter_spacing
    novel_alignment novel_hyphenation novel_bionic_reading novel_paragraph_spacing_tenths
    novel_paragraph_indent_tenths novel_margin_horizontal novel_margin_vertical novel_auto_scroll_speed
    novel_volume_keys novel_volume_keys_inverted download_directory pref_storage_usage
    pref_download_only_over_wifi_key save_chapter_as_cbz split_tall_images concurrent_source_downloads
    concurrent_page_downloads pref_remove_after_marked_as_read_key remove_after_read_slots
    remove_exclude_categories pref_remove_bookmarked download_new download_new_categories
    auto_download_while_reading delete_removed_chapters browse_hide_in_library_items
    browse_show_duplicate_in_library_items automatic_ext_updates auto_update_extensions
    pref_edit_extension_repos ext_revoke_trust only_search_pinned manga_suggestions
    manga_suggestions_source precache_cover_choices manga_relations show_browse_search_history
    pref_clear_search_history source_migration skip_pre_migration match_pinned_sources
    match_enabled_sources show_nsfw_source use_biometrics lock_after secure_screen_v2 pref_create_backup
    pref_restore_backup pref_export_database backup_interval backup_directory backup_slots
    dump_crash_logs debug_info disable_batt_opt pref_dont_kill_my_app pref_clear_cache_key
    clean_downloaded_chapters clear_database refresh_lib_covers refresh_lib_meta refresh_teacking_meta
    clear_cached_not_library clear_cookies doh_provider default_user_agent
"""
