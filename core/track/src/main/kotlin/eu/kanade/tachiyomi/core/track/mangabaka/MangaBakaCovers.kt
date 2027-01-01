package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.COVER_FIRST
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.COVER_LATEST
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.COVER_TYPE_ANY
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.LANGUAGE_ANY
import eu.kanade.tachiyomi.core.track.metadata.CoverFront
import eu.kanade.tachiyomi.core.track.metadata.CoverQuality

/** Picks one of the extra covers (volumes, seasons, ...) MangaBaka keeps for a series, as J2K's `MangaBakaCovers`. */
internal object MangaBakaCovers {
    /**
     * The cover [options] ask for: with [MangaBakaMetadataOptions.coverMode] [COVER_LATEST] the highest numbered one,
     * with [COVER_FIRST] the lowest, of the type the options name, or any front cover, and, unless they allow any,
     * rated safe. A cover that is too small to be sharp is only taken when every other one is.
     *
     * @param images the extra covers of the series.
     * @param language only covers in this language, [LANGUAGE_ANY] for all of them. "zh" also matches "zh-Hant".
     * @param options the cover mode, the type of cover and whether only safe ones are taken.
     * @param originalLanguage the language the series was published in. Of covers with the same number, the one in
     *   this language wins, then the biggest, as the same cover is on several sites, then the newest upload.
     * @return the cover, or null if none is left after filtering or the mode isn't one of the two.
     */
    fun choose(
        images: List<MangaBakaImage>,
        language: String,
        options: MangaBakaMetadataOptions,
        originalLanguage: String?,
    ): MangaBakaImage? {
        val candidates =
            images
                .asSequence()
                .filter { it.url != null }
                .filter { !options.isCoverSafeOnly || it.contentRating == null || it.isSafe() }
                .filter { it.isOfType(options.coverType) }
                .filter { language == LANGUAGE_ANY || language.isEmpty() || it.matchesLanguage(language) }
                .toList()

        fun MangaBakaImage.isOriginalLanguage(): Boolean = originalLanguage != null && matchesLanguage(originalLanguage)

        val newestFirst =
            compareBy<MangaBakaImage>(
                { it.quality() },
                { it.indexNumeric ?: Double.NEGATIVE_INFINITY },
                { it.isOriginalLanguage() },
                { it.pixels() },
                { it.createdAt.orEmpty() },
            )
        val oldestFirst =
            compareBy<MangaBakaImage>(
                { -it.quality().ordinal },
                { it.indexNumeric ?: Double.POSITIVE_INFINITY },
                { !it.isOriginalLanguage() },
                { -it.pixels() },
                { it.createdAt.orEmpty() },
            )

        return when (options.coverMode) {
            COVER_LATEST -> candidates.maxWithOrNull(newestFirst)
            COVER_FIRST -> candidates.minWithOrNull(oldestFirst)
            else -> null
        }
    }

    // Any type is any that shows the front: MangaBaka keeps back covers and posters next to them as "other".
    private fun MangaBakaImage.isOfType(wanted: String): Boolean =
        if (wanted == COVER_TYPE_ANY) {
            CoverFront.isShownBy(type = type, note = note)
        } else {
            type.equals(wanted, ignoreCase = true)
        }

    private fun MangaBakaImage.isSafe(): Boolean = contentRating == MangaBakaItem.SAFE_RATING

    // One whose size MangaBaka doesn't know is not held against it.
    private fun MangaBakaImage.quality(): CoverQuality =
        CoverQuality.ofSize(width = raw?.width, height = raw?.height).takeIf { it != CoverQuality.UNKNOWN }
            ?: CoverQuality.GOOD

    private fun MangaBakaImage.pixels(): Long = (raw?.width ?: 0).toLong() * (raw?.height ?: 0)
}
