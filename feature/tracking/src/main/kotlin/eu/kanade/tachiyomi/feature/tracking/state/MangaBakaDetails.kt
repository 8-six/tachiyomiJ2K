package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions

/** The single choices of J2K's MangaBaka details; its orders are in [TrackerDetailsSettings.orders]. */
@Immutable
data class MangaBakaDetails(
    val coverMode: String = MangaBakaMetadataOptions.COVER_LATEST,
    val coverType: String = MangaBakaMetadataOptions.COVER_TYPE_ANY,
    /** The tag groups kept; none is all of them. */
    val tagCategories: Set<String> = emptySet(),
) {
    /** The language, type and safety filters only apply to the extra covers, not to the main one. */
    val isFilteringCovers: Boolean
        get() = coverMode != MangaBakaMetadataOptions.COVER_DEFAULT

    companion object {
        const val COVER_TYPE_VOLUME = "volume"
        const val COVER_TYPE_SEASON = "season"
    }
}
