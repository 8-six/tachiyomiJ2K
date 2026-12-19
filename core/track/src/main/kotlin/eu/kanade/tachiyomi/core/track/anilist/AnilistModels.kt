package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerIds
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// J2K's reading date that asks AniList to clear the date.
private const val CLEARED_DATE = -1L

// The AniList `MediaListStatus` of each tracker status, as J2K maps them both ways.
private val LIST_STATUSES =
    mapOf(
        Anilist.READING to "CURRENT",
        Anilist.COMPLETED to "COMPLETED",
        Anilist.PAUSED to "PAUSED",
        Anilist.DROPPED to "DROPPED",
        Anilist.PLAN_TO_READ to "PLANNING",
        Anilist.REREADING to "REPEATING",
    )

/** A search result as J2K's `ALManga.toTrack`. */
internal fun AnilistDto.Media.toTrackSearch(): TrackSearch =
    TrackSearch(
        track =
            Track(
                syncId = TrackerIds.ANILIST,
                mediaId = id,
                title = title.userPreferred,
                totalChapters = chapters ?: 0,
                trackingUrl = AnilistApi.mangaUrl(id),
            ),
        coverUrl = coverImage.large,
        summary = description.orEmpty(),
        publishingStatus = status.orEmpty(),
        publishingType = format.orEmpty().replace(oldChar = '_', newChar = '-'),
        startDate = startDate.toLocalDate()?.toString().orEmpty(),
    )

/** An entry of the user's list as J2K's `ALUserManga.toTrack`. */
internal fun AnilistDto.MediaListEntry.toTrack(zone: ZoneId): Track =
    Track(
        syncId = TrackerIds.ANILIST,
        mediaId = media.id,
        libraryId = id,
        title = media.title.userPreferred,
        lastChapterRead = progress.toFloat(),
        totalChapters = media.chapters ?: 0,
        score = scoreRaw.toFloat(),
        status = toTrackStatus(status),
        startedReadingDate = startedAt.toEpochMillis(zone),
        finishedReadingDate = completedAt.toEpochMillis(zone),
        isPrivate = isPrivate,
    )

/** The AniList `MediaListStatus` of a tracker [status]; unknown statuses are `CURRENT`, as in J2K. */
internal fun toAnilistStatus(status: Int): String = LIST_STATUSES[status] ?: LIST_STATUSES.getValue(Anilist.READING)

/** The tracker status of an AniList `MediaListStatus`; unknown ones are reading, as in J2K. */
internal fun toTrackStatus(listStatus: String): Int =
    LIST_STATUSES.entries.firstOrNull { it.value == listStatus }?.key ?: Anilist.READING

/**
 * The AniList date of a reading date, as J2K's `createDate`: -1 clears the date on AniList (an
 * empty date), 0 leaves it out (null), anything else is the day it falls on in [zone].
 */
internal fun anilistDate(
    millis: Long,
    zone: ZoneId,
): AnilistDto.FuzzyDate? =
    when (millis) {
        CLEARED_DATE -> {
            AnilistDto.FuzzyDate()
        }

        0L -> {
            null
        }

        else -> {
            val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

            AnilistDto.FuzzyDate(year = date.year, month = date.monthValue, day = date.dayOfMonth)
        }
    }

/** The start of the day in [zone], or 0 when AniList has no full date, as J2K's `parseDate`. */
internal fun AnilistDto.FuzzyDate?.toEpochMillis(zone: ZoneId): Long =
    toLocalDate()
        ?.atStartOfDay(zone)
        ?.toInstant()
        ?.toEpochMilli()
        ?: 0L

private fun AnilistDto.FuzzyDate?.toLocalDate(): LocalDate? {
    val year = this?.year
    val month = this?.month
    val day = this?.day

    return if (year == null || month == null || day == null) {
        null
    } else {
        try {
            LocalDate.of(year, month, day)
        } catch (_: DateTimeException) {
            null
        }
    }
}
