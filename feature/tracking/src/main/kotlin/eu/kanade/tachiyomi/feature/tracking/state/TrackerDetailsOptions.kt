package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataOrders
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSettings
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata

/** What the settings ask of the metadata sync, as J2K's `TrackPreferences` hands it to `TrackMetadataSync`. */
fun TrackerDetailsSettings.metadataSettings(): TrackMetadataSettings =
    TrackMetadataSettings(
        fields = syncedFields,
        trackers = items(TrackerDetailsOrder.TRACKERS),
        trackerFields = trackerFields.mapValues { (_, keys) -> TrackWorkMetadata.Field.fromKeys(keys) },
        isFillingGaps = isEnabled(TrackerDetailsSwitch.FILL_GAPS),
        isUsingAnonymousTrackers = isEnabled(TrackerDetailsSwitch.ANONYMOUS_TRACKERS),
        isPickingBestCover = coverSelection == TrackPreferenceKeys.COVER_BEST_QUALITY,
        tagsMode = tagsMode,
        isAddingSeriesTypeTag = isEnabled(TrackerDetailsSwitch.SERIES_TYPE_TAG),
        isAppendingAlternativeTitles = isEnabled(TrackerDetailsSwitch.ALTERNATIVE_TITLES),
        isOverwritingEdits = isEnabled(TrackerDetailsSwitch.OVERWRITE_EDITS),
        isSyncingOnLink = isEnabled(TrackerDetailsSwitch.AUTO_SYNC),
        isSyncingOnRefresh = isEnabled(TrackerDetailsSwitch.SYNC_ON_REFRESH),
    )

/** What AniList, MyAnimeList, Kitsu, Bangumi and ComicK read when they build a work's details. */
fun TrackerDetailsSettings.metadataOptions(): MetadataOptions =
    MetadataOptions(
        titleOrder = TrackMetadataOrders.enabledKeys(items(TrackerDetailsOrder.TITLES)),
        isHidingSpoilerTags = isEnabled(TrackerDetailsSwitch.HIDE_SPOILER_TAGS),
        minTagRank = minTagRank,
        isUsingComickLatestCover = isEnabled(TrackerDetailsSwitch.COMICK_LATEST_COVER),
    )

/** What MangaBaka reads for its titles, covers and tags. */
fun TrackerDetailsSettings.mangaBakaOptions(): MangaBakaMetadataOptions =
    MangaBakaMetadataOptions(
        titleLanguages = TrackMetadataOrders.enabledKeys(items(TrackerDetailsOrder.MANGABAKA_TITLES)),
        coverMode = mangaBaka.coverMode,
        coverLanguages = TrackMetadataOrders.enabledKeys(items(TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES)),
        coverType = mangaBaka.coverType,
        isCoverSafeOnly = isEnabled(TrackerDetailsSwitch.MANGABAKA_COVER_SAFE_ONLY),
        tagCategories = mangaBaka.tagCategories,
        isHidingSpoilerTags = isEnabled(TrackerDetailsSwitch.MANGABAKA_HIDE_SPOILER_TAGS),
        isHidingExplicitTags = isEnabled(TrackerDetailsSwitch.MANGABAKA_HIDE_EXPLICIT_TAGS),
    )
