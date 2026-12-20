package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/**
 * The rows of Settings > Advanced that search finds, with J2K's keys. The action rows hold no value, so none has a
 * default; the network rows hold one that this page's view model restores, not the shared settings one.
 */
object SettingsAdvancedItems {
    val dumpCrashLogs =
        advanced(key = "dump_crash_logs", titleRes = R.string.dump_crash_logs, summaryRes = R.string.saves_error_logs)

    val debugInfo = advanced(key = "debug_info", titleRes = R.string.pref_debug_info)

    val disableBatteryOptimization =
        advanced(
            key = "disable_batt_opt",
            titleRes = R.string.disable_battery_optimization,
            summaryRes = R.string.disable_if_issues_with_updating,
            categoryRes = R.string.label_background_activity,
        )

    val dontKillMyApp =
        advanced(
            key = "pref_dont_kill_my_app",
            titleRes = R.string.dont_kill_my_app,
            summaryRes = R.string.about_dont_kill_my_app,
            categoryRes = R.string.label_background_activity,
        )

    val clearChapterCache = advanced(key = "pref_clear_cache_key", titleRes = R.string.clear_chapter_cache)

    val cleanDownloadedChapters =
        advanced(
            key = "clean_downloaded_chapters",
            titleRes = R.string.clean_up_downloaded_chapters,
            summaryRes = R.string.delete_unused_chapters,
        )

    val clearDatabase =
        advanced(
            key = "clear_database",
            titleRes = R.string.clear_database,
            summaryRes = R.string.clear_database_summary,
        )

    val refreshCovers =
        advanced(
            key = "refresh_lib_covers",
            titleRes = R.string.refresh_library_covers,
            summaryRes = R.string.refresh_library_covers_summary,
        )

    val refreshMetadata =
        advanced(
            key = "refresh_lib_meta",
            titleRes = R.string.refresh_library_metadata,
            summaryRes = R.string.updates_covers_genres_desc,
        )

    val refreshTracking =
        advanced(
            key = "refresh_teacking_meta",
            titleRes = R.string.refresh_tracking_metadata,
            summaryRes = R.string.updates_tracking_details,
        )

    /** J2K's two cover cleanups are one row: Coil's disk cache keeps library and browse covers together. */
    val clearCoverCache =
        advanced(
            key = "clear_cached_not_library",
            titleRes = R.string.clear_cover_cache,
            summaryRes = R.string.clear_cover_cache_summary,
        )

    val clearCookies = network(key = "clear_cookies", titleRes = R.string.clear_cookies)

    val doh = network(key = "doh_provider", titleRes = R.string.doh)

    val userAgent = network(key = "default_user_agent", titleRes = R.string.user_agent_string)

    /** In the page's order: debug, background activity, data, then J2K's Network category. */
    val all: List<SettingsItem> =
        listOf(
            dumpCrashLogs,
            debugInfo,
            disableBatteryOptimization,
            dontKillMyApp,
            clearChapterCache,
            clearCoverCache,
            cleanDownloadedChapters,
            clearDatabase,
            refreshCovers,
            refreshMetadata,
            refreshTracking,
            clearCookies,
            doh,
            userAgent,
        )

    /** Values `SettingsAdvancedViewModel` reads, writes and restores itself. */
    val storedKeys: Set<String> = setOf(doh.key, userAgent.key)

    val actionKeys: Set<String> = all.map { item -> item.key }.toSet() - storedKeys

    private fun advanced(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
        @StringRes categoryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.ADVANCED,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
    )

    private fun network(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = advanced(key = key, titleRes = titleRes, summaryRes = summaryRes, categoryRes = R.string.network)
}
