package eu.kanade.tachiyomi.ui.navigation

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.state.SettingsSearchEntries
import eu.kanade.tachiyomi.feature.settings.state.SettingsSearchEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerAccount
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginKind
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import eu.kanade.tachiyomi.feature.settings.R as SettingsR
import eu.kanade.tachiyomi.feature.tracking.R as TrackingR

private const val DETAILS_KEY = "tracker_details/"
private const val SERVICE_KEY = "tracker/"

private val TRACKING_ROWS =
    listOf(
        TrackingSearchRow(
            key = "update_after_reading",
            titleRes = TrackingR.string.tracking_update_after_reading,
            summaryRes = TrackingR.string.tracking_update_after_reading_summary,
            categoryRes = TrackingR.string.tracking_progress,
            isInDetails = false,
        ),
        TrackingSearchRow(
            key = "update_marked_read",
            titleRes = TrackingR.string.tracking_update_marked_read,
            summaryRes = null,
            categoryRes = TrackingR.string.tracking_progress,
            isInDetails = false,
        ),
        TrackingSearchRow(
            key = "auto_sync",
            titleRes = TrackingR.string.tracking_auto_sync,
            summaryRes = TrackingR.string.tracking_auto_sync_summary,
            categoryRes = TrackingR.string.tracking_progress,
            isInDetails = false,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.AUTO_SYNC.key,
            titleRes = TrackingR.string.auto_sync_tracker_details,
            summaryRes = TrackingR.string.auto_sync_tracker_details_summary,
            categoryRes = TrackingR.string.tracker_details_sync,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.SYNC_ON_REFRESH.key,
            titleRes = TrackingR.string.auto_sync_tracker_details_on_refresh,
            summaryRes = TrackingR.string.auto_sync_tracker_details_on_refresh_summary,
            categoryRes = TrackingR.string.tracker_details_sync,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.OVERWRITE_EDITS.key,
            titleRes = TrackingR.string.tracker_details_overwrite_edits,
            summaryRes = TrackingR.string.tracker_details_overwrite_edits_summary,
            categoryRes = TrackingR.string.tracker_details_sync,
        ),
        TrackingSearchRow(
            key = "fields",
            titleRes = TrackingR.string.tracker_details_to_sync,
            summaryRes = null,
            categoryRes = TrackingR.string.tracker_details_sources,
        ),
        TrackingSearchRow(
            key = "trackers",
            titleRes = TrackingR.string.tracker_details_per_tracker,
            summaryRes = TrackingR.string.tracker_details_per_tracker_info,
            categoryRes = TrackingR.string.tracker_details_sources,
        ),
        TrackingSearchRow(
            key = "by_tracker",
            titleRes = TrackingR.string.tracker_details_by_tracker,
            summaryRes = null,
            categoryRes = TrackingR.string.tracker_details_sources,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.FILL_GAPS.key,
            titleRes = TrackingR.string.tracker_details_fill_gaps,
            summaryRes = TrackingR.string.tracker_details_fill_gaps_summary,
            categoryRes = TrackingR.string.tracker_details_sources,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.ANONYMOUS_TRACKERS.key,
            titleRes = TrackingR.string.tracker_details_anonymous,
            summaryRes = TrackingR.string.tracker_details_anonymous_summary,
            categoryRes = TrackingR.string.tracker_details_sources,
        ),
        TrackingSearchRow(
            key = "cover",
            titleRes = TrackingR.string.mangabaka_cover,
            summaryRes = TrackingR.string.tracker_details_cover_selection_summary,
            categoryRes = TrackingR.string.tracker_details_cover,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.COMICK_LATEST_COVER.key,
            titleRes = TrackingR.string.comick_latest_cover,
            summaryRes = TrackingR.string.comick_latest_cover_summary,
            categoryRes = TrackingR.string.tracker_details_cover,
        ),
        TrackingSearchRow(
            key = "titles",
            titleRes = TrackingR.string.tracker_title_style,
            summaryRes = TrackingR.string.tracker_title_style_summary,
            categoryRes = TrackingR.string.tracker_details_titles,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.ALTERNATIVE_TITLES.key,
            titleRes = TrackingR.string.tracker_details_alternative_titles,
            summaryRes = null,
            categoryRes = TrackingR.string.tracker_details_titles,
        ),
        TrackingSearchRow(
            key = "tags_mode",
            titleRes = TrackingR.string.tracker_details_tags_mode,
            summaryRes = null,
            categoryRes = TrackingR.string.tracker_details_field_tags,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.SERIES_TYPE_TAG.key,
            titleRes = TrackingR.string.tracker_details_series_type_tag,
            summaryRes = TrackingR.string.tracker_details_series_type_tag_summary,
            categoryRes = TrackingR.string.tracker_details_field_tags,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.HIDE_SPOILER_TAGS.key,
            titleRes = TrackingR.string.tracker_hide_spoiler_tags,
            summaryRes = TrackingR.string.tracker_hide_spoiler_tags_summary,
            categoryRes = TrackingR.string.tracker_details_field_tags,
        ),
        TrackingSearchRow(
            key = "min_tag_rank",
            titleRes = TrackingR.string.anilist_min_tag_rank,
            summaryRes = TrackingR.string.anilist_min_tag_rank_summary,
            categoryRes = TrackingR.string.tracker_details_field_tags,
        ),
        TrackingSearchRow(
            key = "mangabaka_titles",
            titleRes = TrackingR.string.mangabaka_title_language,
            summaryRes = null,
            categoryRes = TrackingR.string.mangabaka_details,
        ),
        TrackingSearchRow(
            key = "mangabaka_cover",
            titleRes = TrackingR.string.tracker_details_cover,
            summaryRes = null,
            categoryRes = TrackingR.string.mangabaka_details,
        ),
        TrackingSearchRow(
            key = "mangabaka_cover_languages",
            titleRes = TrackingR.string.mangabaka_cover_language,
            summaryRes = null,
            categoryRes = TrackingR.string.mangabaka_details,
        ),
        TrackingSearchRow(
            key = "mangabaka_cover_type",
            titleRes = TrackingR.string.mangabaka_cover_type,
            summaryRes = null,
            categoryRes = TrackingR.string.mangabaka_details,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.MANGABAKA_COVER_SAFE_ONLY.key,
            titleRes = TrackingR.string.mangabaka_cover_safe_only,
            summaryRes = null,
            categoryRes = TrackingR.string.mangabaka_details,
        ),
        TrackingSearchRow(
            key = "mangabaka_tag_categories",
            titleRes = TrackingR.string.mangabaka_tag_categories,
            summaryRes = null,
            categoryRes = TrackingR.string.mangabaka_details,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.MANGABAKA_HIDE_SPOILER_TAGS.key,
            titleRes = TrackingR.string.mangabaka_hide_spoiler_tags,
            summaryRes = null,
            categoryRes = TrackingR.string.mangabaka_details,
        ),
        TrackingSearchRow(
            key = TrackerDetailsSwitch.MANGABAKA_HIDE_EXPLICIT_TAGS.key,
            titleRes = TrackingR.string.mangabaka_hide_explicit_tags,
            summaryRes = null,
            categoryRes = TrackingR.string.mangabaka_details,
        ),
    )

/**
 * The rows of Settings > Tracking and its Tracker details page for the settings search, as J2K indexes them, with the
 * trackers of [state] and whether each is logged in. The app builds them because the two features cannot see each
 * other.
 */
internal fun trackingSearchEntries(
    resources: Resources,
    state: TrackersUiState,
): SettingsSearchEntries {
    val rows = TRACKING_ROWS.map { row -> row.toEntry(resources) }
    val services = state.services.map { it.toEntry(resources, TrackingR.string.tracking_services) }
    val enhanced = state.enhanced.map { it.toEntry(resources, TrackingR.string.tracking_enhanced_services) }

    return SettingsSearchEntries(rows + services + enhanced)
}

/** The page a search hit opens: Tracker details has its own route, the other rows are on their section's page. */
internal fun settingsSearchRoute(
    section: SettingsSection,
    key: String?,
): NavKey =
    if (section == SettingsSection.TRACKING && key.orEmpty().startsWith(DETAILS_KEY)) {
        TrackerDetailsRoute
    } else {
        SettingsRoute(section = section, highlightKey = key)
    }

private fun TrackingSearchRow.toEntry(resources: Resources): SettingsSearchEntry {
    val path = listOfNotNull(TrackingR.string.tracker_details.takeIf { isInDetails }, categoryRes)

    return SettingsSearchEntry(
        section = SettingsSection.TRACKING,
        key = if (isInDetails) DETAILS_KEY + key else key,
        title = resources.getString(titleRes),
        summary = summaryRes?.let(resources::getString).orEmpty(),
        breadcrumb = resources.trackingBreadcrumb(path),
    )
}

private fun TrackerAccount.toEntry(
    resources: Resources,
    @StringRes categoryRes: Int,
): SettingsSearchEntry =
    SettingsSearchEntry(
        section = SettingsSection.TRACKING,
        key = SERVICE_KEY + syncId,
        title = name,
        summary = "",
        breadcrumb = resources.trackingBreadcrumb(listOf(categoryRes)),
        value = statusLabel(resources),
    )

// The same words as the tracker's row.
private fun TrackerAccount.statusLabel(resources: Resources): String =
    if (!isLogged) {
        resources.getString(TrackingR.string.tracking_not_logged_in)
    } else if (loginKind == TrackerLoginKind.ENHANCED) {
        resources.getString(TrackingR.string.tracking_turned_on)
    } else if (username.isNotBlank()) {
        resources.getString(TrackingR.string.tracking_logged_in_as, username)
    } else {
        resources.getString(TrackingR.string.tracking_logged_in_mark)
    }

private fun Resources.trackingBreadcrumb(path: List<Int>): String =
    path.fold(getString(SettingsR.string.settings_tracking)) { parent, res ->
        getString(SettingsR.string.search_breadcrumb, parent, getString(res))
    }
