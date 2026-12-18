package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The debug and data rows of Settings > Advanced, with J2K's keys. They run actions, so none has a default. */
object SettingsAdvancedItems {
    val dumpCrashLogs =
        advanced(key = "dump_crash_logs", titleRes = R.string.dump_crash_logs, summaryRes = R.string.saves_error_logs)

    val debugInfo = advanced(key = "debug_info", titleRes = R.string.pref_debug_info)

    val clearChapterCache = advanced(key = "pref_clear_cache_key", titleRes = R.string.clear_chapter_cache)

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

    val all: List<SettingsItem> =
        listOf(dumpCrashLogs, debugInfo, clearChapterCache, clearDatabase, refreshCovers, refreshMetadata)

    val actionKeys: Set<String> = all.map { item -> item.key }.toSet()

    private fun advanced(
        key: String,
        titleRes: Int,
        summaryRes: Int? = null,
    ) = SettingsItem(key = key, section = SettingsSection.ADVANCED, titleRes = titleRes, summaryRes = summaryRes)
}
