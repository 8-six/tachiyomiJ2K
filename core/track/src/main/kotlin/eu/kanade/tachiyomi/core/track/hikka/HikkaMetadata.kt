package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.toBasicMetadata

/** Hikka's details of a manga, as J2K's `Hikka.getMangaMetadata`: what its search result gives. */
object HikkaMetadata {
    /**
     * [manga] as metadata. The search result spells the media type with spaces, as J2K shows it ("one shot"); the
     * type is read from Hikka's own spelling, or a one-shot or a doujin would lose its type as it did in J2K.
     */
    fun from(manga: TrackSearch): TrackWorkMetadata =
        manga
            .toBasicMetadata()
            .copy(
                seriesType =
                    TrackWorkMetadata.SeriesType.from(
                        manga.publishingType.replace(oldChar = ' ', newChar = '_'),
                    ),
            )
}
