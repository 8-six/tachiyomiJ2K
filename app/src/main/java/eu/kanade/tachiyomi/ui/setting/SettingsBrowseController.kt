package eu.kanade.tachiyomi.ui.setting

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.data.preference.PreferenceKeys
import eu.kanade.tachiyomi.data.preference.asImmediateFlowIn
import eu.kanade.tachiyomi.data.updater.AppDownloadInstallJob
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.ExtensionUpdateJob
import eu.kanade.tachiyomi.extension.ShizukuInstaller
import eu.kanade.tachiyomi.extension.util.ExtensionInstaller
import eu.kanade.tachiyomi.extension.util.TrustExtension
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.migration.MigrationController
import eu.kanade.tachiyomi.ui.source.browse.repos.RepoController
import eu.kanade.tachiyomi.ui.source.searchhistory.clearSearchHistory
import eu.kanade.tachiyomi.util.system.isPackageInstalled
import eu.kanade.tachiyomi.util.system.materialAlertDialog
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.view.openInBrowser
import eu.kanade.tachiyomi.util.view.snack
import eu.kanade.tachiyomi.util.view.withFadeTransaction
import rikka.sui.Sui
import uy.kohesive.injekt.injectLazy

class SettingsBrowseController : SettingsController() {
    private val trustExtension: TrustExtension by injectLazy()

    val sourceManager: SourceManager by injectLazy()
    var updatedExtNotifPref: SwitchPreferenceCompat? = null

    override fun setupPreferenceScreen(screen: PreferenceScreen) =
        screen.apply {
            titleRes = R.string.browse

            preferenceCategory {
                switchPreference {
                    bindTo(preferences.hideInLibraryItems())
                    titleRes = R.string.hide_in_library_items
                }
                switchPreference {
                    bindTo(preferences.showDuplicateInLibraryItems())
                    titleRes = R.string.show_duplicate_in_library_items
                    summaryRes = R.string.show_duplicate_in_library_items_summary
                }
            }

            preferenceCategory {
                titleRes = R.string.extensions
                switchPreference {
                    key = PreferenceKeys.automaticExtUpdates
                    titleRes = R.string.check_for_extension_updates
                    defaultValue = true

                    onChange {
                        it as Boolean
                        ExtensionUpdateJob.setupTask(context, it)
                        true
                    }
                }
                preference {
                    key = "pref_edit_extension_repos"

                    val repoCount = preferences.extensionRepos().get().count()
                    titleRes = R.string.extension_repos
                    if (repoCount > 0) summary = context.resources.getQuantityString(R.plurals.num_repos, repoCount, repoCount)

                    onClick { router.pushController(RepoController().withFadeTransaction()) }
                }
                if (ExtensionManager.canAutoInstallUpdates()) {
                    val intPref =
                        intListPreference(activity) {
                            key = PreferenceKeys.autoUpdateExtensions
                            titleRes = R.string.auto_update_extensions
                            entryRange = 0..2
                            entriesRes =
                                arrayOf(
                                    R.string.over_any_network,
                                    R.string.over_wifi_only,
                                    R.string.dont_auto_update,
                                )
                            defaultValue = AppDownloadInstallJob.ONLY_ON_UNMETERED
                        }
                    val infoPref =
                        if (preferences.extensionInstaller().get() != ExtensionInstaller.SHIZUKU) {
                            infoPreference(R.string.some_extensions_may_not_update)
                        } else {
                            null
                        }
                    val switchPref =
                        switchPreference {
                            key = "notify_ext_updated"
                            isPersistent = false
                            titleRes = R.string.notify_extension_updated
                            isChecked =
                                Notifications.isNotificationChannelEnabled(
                                    context,
                                    Notifications.CHANNEL_EXT_UPDATED,
                                )
                            updatedExtNotifPref = this
                            onChange {
                                false
                            }
                            onClick {
                                val intent =
                                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, BuildConfig.APPLICATION_ID)
                                        putExtra(
                                            Settings.EXTRA_CHANNEL_ID,
                                            Notifications.CHANNEL_EXT_UPDATED,
                                        )
                                    }
                                startActivity(intent)
                            }
                        }
                    preferences.automaticExtUpdates().asImmediateFlowIn(viewScope) { value ->
                        arrayOf(intPref, infoPref, switchPref).forEach { it?.isVisible = value }
                    }
                }

                // 8SIX: moved from Advanced, so every extension setting is in one place
                intListPreference(activity) {
                    bindTo(preferences.extensionInstaller())
                    titleRes = R.string.ext_installer_pref
                    entriesRes =
                        arrayOf(
                            R.string.default_value,
                            R.string.ext_installer_shizuku,
                            R.string.ext_installer_private,
                        )
                    entryValues =
                        listOf(
                            ExtensionInstaller.PACKAGE_INSTALLER,
                            ExtensionInstaller.SHIZUKU,
                            ExtensionInstaller.PRIVATE,
                        )

                    onChange {
                        it as Int
                        if (it == ExtensionInstaller.SHIZUKU) {
                            return@onChange if (!context.isPackageInstalled(ShizukuInstaller.shizukuPkgName) && !Sui.isSui()) {
                                context
                                    .materialAlertDialog()
                                    .setTitle(R.string.ext_installer_shizuku)
                                    .setMessage(R.string.ext_installer_shizuku_unavailable_dialog)
                                    .setPositiveButton(R.string.download) { _, _ ->
                                        openInBrowser(ShizukuInstaller.downloadLink)
                                    }.setNegativeButton(android.R.string.cancel, null)
                                    .show()
                                false
                            } else {
                                true
                            }
                        }
                        true
                    }
                }
                infoPreference(R.string.ext_installer_summary).apply {
                    preferences.extensionInstaller().asImmediateFlowIn(viewScope) {
                        isVisible =
                            it != ExtensionInstaller.PACKAGE_INSTALLER &&
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                    }
                }
                preference {
                    titleRes = R.string.ext_revoke_trust

                    onClick {
                        trustExtension.revokeAll()
                        activity?.toast(R.string.requires_app_restart)
                    }
                }
            }

            preferenceCategory {
                titleRes = R.string.label_global_search
                twoButtonPreference {
                    bindTo(preferences.onlySearchPinned())
                    titleRes = R.string.sources_to_search
                    startTextRes = R.string.all_enabled
                    endTextRes = R.string.pinned_only
                }
                // KMK -->
                preference {
                    titleRes = R.string.source_categories
                    summaryRes = R.string.source_categories_summary
                    onClick { activity?.let { SourceCategoriesDialog(it).showManager() } }
                }
                preference {
                    titleRes = R.string.global_search_source_category
                    preferences.globalSearchSourceCategory().asImmediateFlowIn(viewScope) { name ->
                        summary = name.ifBlank { context.getString(R.string.none) }
                    }
                    onClick { activity?.let { SourceCategoriesDialog(it).showPicker {} } }
                }
                // KMK <--
            }

            // 8SIX -->
            preferenceCategory {
                titleRes = R.string.suggestions
                intListPreference(activity) {
                    bindTo(preferences.mangaSuggestions())
                    titleRes = R.string.show_manga_suggestions
                    entriesRes = arrayOf(R.string.never, R.string.over_wifi_only, R.string.always)
                    entryRange = 0..2
                }
                intListPreference(activity) {
                    bindTo(preferences.mangaSuggestionsSource())
                    titleRes = R.string.manga_suggestions_source
                    entriesRes = arrayOf(R.string.manga_suggestions_from_source, R.string.manga_suggestions_from_trackers)
                    entryRange = 0..1
                }
                intListPreference(activity) {
                    bindTo(preferences.precacheCoverChoices())
                    titleRes = R.string.precache_cover_choices
                    entriesRes = arrayOf(R.string.never, R.string.over_wifi_only, R.string.always)
                    entryRange = 0..2
                }
                switchPreference {
                    bindTo(preferences.mangaRelations())
                    titleRes = R.string.show_related_manga
                    summaryRes = R.string.show_related_manga_summary
                }
                infoPreference(R.string.manga_suggestions_info)
            }
            // 8SIX <--

            preferenceCategory {
                titleRes = R.string.search_history
                switchPreference {
                    bindTo(preferences.showBrowseSearchHistory())
                    titleRes = R.string.show_recent_searches
                }
                preference {
                    key = "pref_clear_search_history"
                    titleRes = R.string.clear_history

                    preferences
                        .browseSearchHistory()
                        .asImmediateFlowIn(viewScope) { history ->
                            isVisible = history.isNotEmpty()
                        }

                    onClick {
                        val oldHistory = preferences.browseSearchHistory().get()
                        preferences.clearSearchHistory()
                        (activity as? MainActivity)?.setUndoSnackBar(
                            view?.snack(R.string.search_history_cleared) {
                                setAction(R.string.undo) {
                                    preferences.browseSearchHistory().set(oldHistory)
                                }
                            },
                        )
                    }
                }
            }

            preferenceCategory {
                titleRes = R.string.migration
                // Only show this if someone has mass migrated manga once

                preference {
                    titleRes = R.string.source_migration
                    onClick { router.pushController(MigrationController().withFadeTransaction()) }
                }
                if (preferences.skipPreMigration().get() ||
                    preferences
                        .migrationSources()
                        .isSet()
                ) {
                    switchPreference {
                        key = PreferenceKeys.skipPreMigration
                        titleRes = R.string.skip_pre_migration
                        summaryRes = R.string.use_last_saved_migration_preferences
                        defaultValue = false
                    }
                }
                preference {
                    key = "match_pinned_sources"
                    titleRes = R.string.match_pinned_sources
                    summaryRes = R.string.only_enable_pinned_for_migration
                    onClick {
                        val ogSources = preferences.migrationSources().get()
                        val pinnedSources =
                            preferences.pinnedCatalogues().get().joinToString("/")
                        preferences.migrationSources().set(pinnedSources)
                        (activity as? MainActivity)?.setUndoSnackBar(
                            view?.snack(
                                R.string.migration_sources_changed,
                            ) {
                                setAction(R.string.undo) {
                                    preferences.migrationSources().set(ogSources)
                                }
                            },
                        )
                    }
                }

                preference {
                    key = "match_enabled_sources"
                    titleRes = R.string.match_enabled_sources
                    summaryRes = R.string.only_enable_enabled_for_migration
                    onClick {
                        val ogSources = preferences.migrationSources().get()
                        val languages = preferences.enabledLanguages().get()
                        val hiddenCatalogues = preferences.hiddenSources().get()
                        val enabledSources =
                            sourceManager
                                .getCatalogueSources()
                                .filter { it.lang in languages }
                                .filterNot { it.id.toString() in hiddenCatalogues }
                                .sortedBy { "(${it.lang}) ${it.name}" }
                                .joinToString("/") { it.id.toString() }
                        preferences.migrationSources().set(enabledSources)
                        (activity as? MainActivity)?.setUndoSnackBar(
                            view?.snack(
                                R.string.migration_sources_changed,
                            ) {
                                setAction(R.string.undo) {
                                    preferences.migrationSources().set(ogSources)
                                }
                            },
                        )
                    }
                }

                infoPreference(R.string.you_can_migrate_in_library)
            }

            preferenceCategory {
                titleRes = R.string.nsfw_sources

                switchPreference {
                    key = PreferenceKeys.showNsfwSource
                    titleRes = R.string.show_in_sources_and_extensions
                    summaryRes = R.string.requires_app_restart
                    defaultValue = true
                }
                infoPreference(R.string.does_not_prevent_unofficial_nsfw)
            }
        }

    override fun onActivityResumed(activity: Activity) {
        super.onActivityResumed(activity)
        updatedExtNotifPref?.isChecked = Notifications.isNotificationChannelEnabled(activity, Notifications.CHANNEL_EXT_UPDATED)
    }
}
