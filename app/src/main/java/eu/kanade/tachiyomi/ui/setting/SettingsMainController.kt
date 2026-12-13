package eu.kanade.tachiyomi.ui.setting

import android.app.ActivityManager
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import androidx.core.content.getSystemService
import androidx.preference.PreferenceScreen
import com.bluelinelabs.conductor.Controller
import com.bluelinelabs.conductor.RouterTransaction
import com.bluelinelabs.conductor.changehandler.SimpleSwapChangeHandler
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.main.FloatingSearchInterface
import eu.kanade.tachiyomi.ui.more.AboutController
import eu.kanade.tachiyomi.ui.setting.search.SettingsSearchController
import eu.kanade.tachiyomi.util.view.activityBinding
import eu.kanade.tachiyomi.util.view.fadeTransactionHandler
import eu.kanade.tachiyomi.util.view.openInBrowser
import eu.kanade.tachiyomi.util.view.withFadeTransaction

class SettingsMainController :
    SettingsController(),
    FloatingSearchInterface {
    init {
        setHasOptionsMenu(true)
    }

    override val tonalIcons = true

    override val showIcons get() = preferences.settingsIcons().get()

    override fun setupPreferenceScreen(screen: PreferenceScreen) =
        with(screen) {
            titleRes = R.string.settings

            // 8SIX: grouped like the system Settings, each entry says what it holds
            preferenceCategory {
                preference {
                    iconRes = R.drawable.ic_tune_24dp
                    titleRes = R.string.general
                    summaryRes = R.string.settings_general_summary
                    onClick { navigateTo(SettingsGeneralController()) }
                }
                preference {
                    iconRes = R.drawable.ic_appearance_outline_24dp
                    titleRes = R.string.appearance
                    summaryRes = R.string.settings_appearance_summary
                    onClick { navigateTo(SettingsAppearanceController()) }
                }
            }
            preferenceCategory {
                preference {
                    iconRes = R.drawable.ic_library_outline_24dp
                    titleRes = R.string.library
                    summaryRes = R.string.settings_library_summary
                    onClick { navigateTo(SettingsLibraryController()) }
                }
                preference {
                    iconRes = R.drawable.ic_read_outline_24dp
                    titleRes = R.string.reader
                    summaryRes = R.string.settings_reader_summary
                    onClick { navigateTo(SettingsReaderController()) }
                }
                preference {
                    iconRes = R.drawable.ic_file_download_24dp
                    titleRes = R.string.downloads
                    summaryRes = R.string.settings_downloads_summary
                    onClick { navigateTo(SettingsDownloadController()) }
                }
                preference {
                    iconRes = R.drawable.ic_browse_outline_24dp
                    titleRes = R.string.browse
                    summaryRes = R.string.settings_browse_summary
                    onClick { navigateTo(SettingsBrowseController()) }
                }
                preference {
                    iconRes = R.drawable.ic_sync_24dp
                    titleRes = R.string.tracking
                    summaryRes = R.string.settings_tracking_summary
                    onClick { navigateTo(SettingsTrackingController()) }
                }
            }
            preferenceCategory {
                preference {
                    iconRes = R.drawable.ic_backup_restore_24dp
                    titleRes = R.string.backup_and_restore
                    summaryRes = R.string.settings_backup_summary
                    onClick { navigateTo(SettingsBackupController()) }
                }
                preference {
                    iconRes = R.drawable.ic_security_24dp
                    titleRes = R.string.security
                    summaryRes = R.string.settings_security_summary
                    onClick { navigateTo(SettingsSecurityController()) }
                }
                preference {
                    iconRes = R.drawable.ic_code_24dp
                    titleRes = R.string.advanced
                    summaryRes = R.string.settings_advanced_summary
                    onClick { navigateTo(SettingsAdvancedController()) }
                }
            }
            preferenceCategory {
                preference {
                    iconRes = R.drawable.ic_info_outline_24dp
                    titleRes = R.string.about
                    summaryRes = R.string.settings_about_summary
                    onClick { navigateTo(AboutController()) }
                }
            }
            this
        }

    override fun onCreateOptionsMenu(
        menu: Menu,
        inflater: MenuInflater,
    ) {
        inflater.inflate(R.menu.settings_main, menu)
        // Change hint to show global search.
        activityBinding?.searchToolbar?.searchQueryHint = applicationContext?.getString(R.string.search_settings)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_help -> openInBrowser(URL_HELP)
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onActionViewExpand(item: MenuItem?) {
        val isLowRam = activity?.getSystemService<ActivityManager>()?.isLowRamDevice == true
        router.pushController(
            RouterTransaction
                .with(SettingsSearchController())
                .pushChangeHandler(SimpleSwapChangeHandler(removesFromViewOnPush = isLowRam))
                .popChangeHandler(fadeTransactionHandler()),
        )
    }

    private fun navigateTo(controller: Controller) {
        router.pushController(controller.withFadeTransaction())
    }

    private companion object {
        private const val URL_HELP = "https://mihon.app/docs/guides/troubleshooting/"
    }
}
