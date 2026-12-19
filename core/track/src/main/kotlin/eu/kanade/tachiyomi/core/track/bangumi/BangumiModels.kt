package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds

// Bangumi's collection types are the tracker's own status ids.
private val collectionTypes =
    setOf(Bangumi.PLAN_TO_READ, Bangumi.COMPLETED, Bangumi.READING, Bangumi.ON_HOLD, Bangumi.DROPPED)

/** The collection type Bangumi stores for this track's status. Only Bangumi's own statuses exist. */
fun Track.toApiStatus(): Int {
    require(status in collectionTypes) { "Unknown Bangumi status: $status" }

    return status
}

/** The tracker status of this collection entry. A type Bangumi doesn't document is an unreadable response. */
fun CollectionResponse.trackStatus(): Int =
    type?.takeIf { it in collectionTypes } ?: throw TrackerException.InvalidResponse(TrackerIds.BANGUMI)
