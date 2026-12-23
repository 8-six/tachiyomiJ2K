package eu.kanade.tachiyomi.ui.navigation

import androidx.annotation.StringRes

/** One row of the tracking pages for the settings search; [isInDetails] rows sit on the Tracker details page. */
internal data class TrackingSearchRow(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int?,
    @StringRes val categoryRes: Int,
    val isInDetails: Boolean = true,
)
