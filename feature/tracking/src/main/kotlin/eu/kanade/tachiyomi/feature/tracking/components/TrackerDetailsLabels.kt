package eu.kanade.tachiyomi.feature.tracking.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.MangaBakaDetails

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

/** J2K's MangaBaka cover choices. */
internal val MangaBakaCoverModes: List<Pair<String, Int>> =
    listOf(
        MangaBakaMetadataOptions.COVER_DEFAULT to R.string.mangabaka_cover_default,
        MangaBakaMetadataOptions.COVER_LATEST to R.string.mangabaka_cover_latest,
        MangaBakaMetadataOptions.COVER_FIRST to R.string.mangabaka_cover_first,
    )

internal val MangaBakaCoverTypes: List<Pair<String, Int>> =
    listOf(
        MangaBakaMetadataOptions.COVER_TYPE_ANY to R.string.mangabaka_cover_type_any,
        MangaBakaDetails.COVER_TYPE_VOLUME to R.string.mangabaka_cover_type_volume,
        MangaBakaDetails.COVER_TYPE_SEASON to R.string.mangabaka_cover_type_season,
    )

/** The labels of the picked field [keys]; none and every one read as all, as J2K stores them. */
@Suppress("UnstableCollections") // Read once for a label; nothing skips on it.
@Composable
@ReadOnlyComposable
internal fun fieldsSummary(keys: Set<String>): String {
    val fields = TrackWorkMetadata.Field.fromKeys(keys)

    return if (fields.size == TrackWorkMetadata.Field.entries.size) {
        stringResource(R.string.tracker_details_all)
    } else {
        fieldNames(fields)
    }
}

/** What a tracker provides under the field [keys], said in full under its name. */
@Suppress("UnstableCollections") // Read once for a label; nothing skips on it.
@Composable
@ReadOnlyComposable
internal fun providedSummary(keys: Set<String>): String {
    val fields = TrackWorkMetadata.Field.fromKeys(keys)

    return if (fields.size == TrackWorkMetadata.Field.entries.size) {
        stringResource(R.string.tracker_details_every_detail)
    } else {
        fieldNames(fields)
    }
}

@Suppress("UnstableCollections") // Read once for a label; nothing skips on it.
@Composable
@ReadOnlyComposable
private fun fieldNames(fields: Set<TrackWorkMetadata.Field>): String =
    TrackWorkMetadata.Field.entries
        .filter { it in fields }
        .map { stringResource(it.labelRes) }
        .joinToString()
        .ifEmpty { stringResource(R.string.tracker_details_none) }
