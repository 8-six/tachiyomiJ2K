package eu.kanade.tachiyomi.feature.tracking.components

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.feature.tracking.R

@get:StringRes
internal val TrackWorkMetadata.Field.labelRes: Int
    get() =
        when (this) {
            TrackWorkMetadata.Field.TITLE -> R.string.tracker_details_field_title
            TrackWorkMetadata.Field.AUTHORS -> R.string.tracker_details_field_author
            TrackWorkMetadata.Field.ARTISTS -> R.string.tracker_details_field_artist
            TrackWorkMetadata.Field.DESCRIPTION -> R.string.tracker_details_field_description
            TrackWorkMetadata.Field.COVER -> R.string.tracker_details_field_cover
            TrackWorkMetadata.Field.TAGS -> R.string.tracker_details_field_tags
            TrackWorkMetadata.Field.STATUS -> R.string.tracker_details_field_status
        }

/** J2K's cover choices, in the order its picker lists them. */
internal val CoverSelections: List<Pair<String, Int>> =
    listOf(
        TrackPreferenceKeys.COVER_BEST_QUALITY to R.string.tracker_details_cover_best_quality,
        TrackPreferenceKeys.COVER_FIRST_TRACKER to R.string.tracker_details_cover_first_tracker,
    )

internal val TagsModes: List<Pair<String, Int>> =
    listOf(
        MetadataApply.TAGS_REPLACE to R.string.tracker_details_tags_replace,
        MetadataApply.TAGS_ADD to R.string.tracker_details_tags_add,
    )

@StringRes
internal fun List<Pair<String, Int>>.labelOf(value: String): Int = (firstOrNull { it.first == value } ?: first()).second
