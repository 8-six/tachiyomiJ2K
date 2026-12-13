package eu.kanade.tachiyomi.ui.setting

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.doOnNextLayout
import androidx.core.view.isVisible
import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.asImmediateFlow
import eu.kanade.tachiyomi.data.preference.asImmediateFlowIn
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.SideNavMode
import eu.kanade.tachiyomi.util.system.appDelegateNightMode
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getPrefTheme
import eu.kanade.tachiyomi.util.system.isInNightMode
import eu.kanade.tachiyomi.util.view.activityBinding
import eu.kanade.tachiyomi.util.view.moveRecyclerViewUp
import kotlinx.coroutines.flow.launchIn
import kotlin.math.max
import eu.kanade.tachiyomi.data.preference.PreferenceKeys as Keys

class SettingsAppearanceController : SettingsController() {
    var lastThemeXLight: Int? = null
    var lastThemeXDark: Int? = null
    var themePreference: ThemePreference? = null

    @SuppressLint("NotifyDataSetChanged")
    override fun setupPreferenceScreen(screen: PreferenceScreen) =
        screen.apply {
            titleRes = R.string.appearance

            preferenceCategory {
                titleRes = R.string.app_theme

                themePreference =
                    themePreference {
                        key = "theme_preference"
                        titleRes = R.string.app_theme
                        lastScrollPostionLight = lastThemeXLight
                        lastScrollPostionDark = lastThemeXDark
                        summary = context.getString(context.getPrefTheme(preferences).nameRes)
                        activity = this@SettingsAppearanceController.activity
                    }

                switchPreference {
                    key = "night_mode_switch"
                    isPersistent = false
                    titleRes = R.string.follow_system_theme
                    isChecked =
                        preferences.nightMode().get() == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM

                    onChange {
                        if (it == true) {
                            preferences.nightMode().set(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                            (activity as? MainActivity)?.recreateFully() ?: activity?.recreate()
                        } else {
                            preferences.nightMode().set(context.appDelegateNightMode())
                            themePreference?.fastAdapterLight?.notifyDataSetChanged()
                            themePreference?.fastAdapterDark?.notifyDataSetChanged()
                        }
                        true
                    }
                    preferences
                        .nightMode()
                        .asImmediateFlow { mode ->
                            isChecked = mode == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                        }.launchIn(viewScope)
                }

                switchPreference {
                    key = Keys.themeDarkAmoled
                    titleRes = R.string.pure_black_dark_mode
                    defaultValue = false

                    preferences.nightMode().asImmediateFlowIn(viewScope) { mode ->
                        isVisible = mode != AppCompatDelegate.MODE_NIGHT_NO
                    }

                    onChange {
                        if (context.isInNightMode()) {
                            (activity as? MainActivity)?.recreateFully() ?: activity?.recreate()
                        } else {
                            themePreference?.fastAdapterDark?.notifyDataSetChanged()
                        }
                        true
                    }
                }

                // 8SIX -->
                intListPreference(activity) {
                    bindTo(preferences.colorContrast())
                    titleRes = R.string.color_contrast
                    entriesRes = arrayOf(R.string.contrast_standard, R.string.contrast_medium, R.string.contrast_high)
                    entryRange = 0..2
                    onChange {
                        listView.post { (activity as? MainActivity)?.recreateFully() ?: activity?.recreate() }
                        true
                    }
                }
                // 8SIX <--
            }

            preferenceCategory {
                // 8SIX: how the app looks besides its colors
                titleRes = R.string.appearance_style

                intListPreference(activity) {
                    bindTo(preferences.cornerStyle())
                    titleRes = R.string.corner_style
                    entriesRes = arrayOf(R.string.corners_rounded, R.string.corners_more_rounded, R.string.corners_square)
                    entryRange = 0..2
                    onChange {
                        listView.post { (activity as? MainActivity)?.recreateFully() ?: activity?.recreate() }
                        true
                    }
                }

                intListPreference(activity) {
                    bindTo(preferences.appFont())
                    titleRes = R.string.app_font
                    summaryRes = R.string.app_font_summary
                    entriesRes = arrayOf(R.string.font_system, R.string.font_rounded, R.string.font_serif)
                    entryRange = 0..2
                    onChange {
                        listView.post { (activity as? MainActivity)?.recreateFully() ?: activity?.recreate() }
                        true
                    }
                }

                switchPreference {
                    bindTo(preferences.useLargeToolbar())
                    titleRes = R.string.expanded_toolbar
                    summaryRes = R.string.show_larger_toolbar

                    onChange {
                        val useLarge = it as Boolean
                        activityBinding?.appBar?.setToolbarModeBy(this@SettingsAppearanceController, !useLarge)
                        activityBinding?.appBar?.hideBigView(!useLarge, !useLarge)
                        activityBinding?.toolbar?.alpha = 1f
                        activityBinding?.toolbar?.translationY = 0f
                        activityBinding?.toolbar?.isVisible = true
                        activityBinding?.appBar?.doOnNextLayout {
                            listView.requestApplyInsets()
                            listView.post {
                                if (useLarge) {
                                    moveRecyclerViewUp(true)
                                } else {
                                    activityBinding?.appBar?.updateAppBarAfterY(listView)
                                }
                            }
                        }
                        true
                    }
                }
                // 8SIX -->
                intListPreference(activity) {
                    bindTo(preferences.uiDensity())
                    titleRes = R.string.ui_density
                    entriesRes = arrayOf(R.string.ui_density_spacious, R.string.ui_density_comfortable, R.string.ui_density_compact)
                    entryRange = 0..2
                    onChange {
                        // Rows already shown keep their spacing, so every screen is rebuilt with the new one
                        listView.post { (activity as? MainActivity)?.recreateFully() ?: activity?.recreate() }
                        true
                    }
                }

                switchPreference {
                    bindTo(preferences.reduceMotion())
                    titleRes = R.string.reduce_motion
                    summaryRes = R.string.reduce_motion_summary
                }

                switchPreference {
                    bindTo(preferences.settingsIcons())
                    titleRes = R.string.settings_icons
                    summaryRes = R.string.settings_icons_summary
                    onChange {
                        listView.post { (activity as? MainActivity)?.recreateFully() ?: activity?.recreate() }
                        true
                    }
                }

                infoPreference(R.string.settings_modified_hint)
                // 8SIX <--
            }

            preferenceCategory {
                titleRes = R.string.details_page
                switchPreference {
                    key = Keys.themeMangaDetails
                    titleRes = R.string.theme_buttons_based_on_cover
                    defaultValue = true
                }
                switchPreference {
                    key = Keys.renderDescriptionImages
                    titleRes = R.string.render_description_images
                    summaryRes = R.string.render_description_images_summary
                    defaultValue = true
                }
                switchPreference {
                    key = Keys.showChapterMissingWarnings
                    titleRes = R.string.show_missing_chapters
                    summaryRes = R.string.show_missing_chapters_summary
                    defaultValue = true
                }
            }

            preferenceCategory {
                titleRes = R.string.navigation

                switchPreference {
                    key = Keys.hideBottomNavOnScroll
                    titleRes = R.string.hide_bottom_nav
                    summaryRes = R.string.hides_on_scroll
                    defaultValue = true
                }
                // 8SIX -->
                intListPreference(activity) {
                    bindTo(preferences.navLabels())
                    titleRes = R.string.nav_labels
                    entriesRes = arrayOf(R.string.always, R.string.nav_labels_selected, R.string.never)
                    entryRange = 0..2
                    onChange {
                        listView.post { (activity as? MainActivity)?.recreateFully() ?: activity?.recreate() }
                        true
                    }
                }
                intListPreference(activity) {
                    bindTo(preferences.novelsTab())
                    titleRes = R.string.novels_tab
                    summaryRes = R.string.novels_tab_summary
                    entriesRes = arrayOf(R.string.automatic, R.string.always, R.string.never)
                    entryRange = 0..2
                    onChange {
                        listView.post { (activity as? MainActivity)?.updateNovelsTab() }
                        true
                    }
                }
                // 8SIX <--

                intListPreference(activity) {
                    key = Keys.sideNavIconAlignment
                    titleRes = R.string.side_nav_icon_alignment
                    entriesRes = arrayOf(R.string.top, R.string.center, R.string.bottom)
                    entryRange = 0..2
                    defaultValue = 1
                    isVisible = max(
                        context.resources.displayMetrics.widthPixels,
                        context.resources.displayMetrics.heightPixels,
                    ) >= 720.dpToPx
                }

                intListPreference(activity) {
                    key = Keys.sideNavMode
                    titleRes = R.string.use_side_navigation
                    val values = SideNavMode.entries
                    entriesRes = values.map { it.stringRes }.toTypedArray()
                    entryValues = values.map { it.prefValue }
                    defaultValue = SideNavMode.DEFAULT.prefValue

                    onChange {
                        (activity as? MainActivity)?.recreateFully() ?: activity?.recreate()
                        true
                    }
                }

                infoPreference(R.string.by_default_side_nav_info)
            }
        }

    override fun onDestroyView(view: View) {
        super.onDestroyView(view)
        themePreference = null
    }

    override fun onSaveViewState(
        view: View,
        outState: Bundle,
    ) {
        outState.putInt(::lastThemeXLight.name, themePreference?.lastScrollPostionLight ?: 0)
        outState.putInt(::lastThemeXDark.name, themePreference?.lastScrollPostionDark ?: 0)
        super.onSaveInstanceState(outState)
    }

    override fun onRestoreViewState(
        view: View,
        savedViewState: Bundle,
    ) {
        super.onRestoreViewState(view, savedViewState)
        lastThemeXLight = savedViewState.getInt(::lastThemeXLight.name)
        lastThemeXDark = savedViewState.getInt(::lastThemeXDark.name)
        themePreference?.lastScrollPostionLight = lastThemeXLight
        themePreference?.lastScrollPostionDark = lastThemeXDark
    }
}
