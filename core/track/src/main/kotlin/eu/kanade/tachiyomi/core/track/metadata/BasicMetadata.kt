package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.TrackSearch

/** For trackers that only give what a search result has: title, summary, cover, status and type. */
fun TrackSearch.toBasicMetadata(): TrackWorkMetadata =
    TrackWorkMetadata(
        remoteId = track.mediaId,
        title = track.title.takeIf { it.isNotBlank() },
        coverUrl = coverUrl.takeIf { it.isNotBlank() },
        description = MetadataText.cleanDescription(summary),
        status = MetadataText.status(publishingStatus),
        seriesType = TrackWorkMetadata.SeriesType.from(publishingType),
    )
