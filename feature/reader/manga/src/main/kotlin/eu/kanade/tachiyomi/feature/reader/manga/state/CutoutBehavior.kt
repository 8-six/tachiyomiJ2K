package eu.kanade.tachiyomi.feature.reader.manga.state

/** `pager_cutout_behavior`: J2K's pad, start past the cutout, or ignore it. */
enum class CutoutBehavior {
    PAD,
    START_EXTENDED,
    IGNORE,
    ;

    companion object {
        fun fromPreference(value: Int): CutoutBehavior = entries.getOrNull(value) ?: PAD
    }
}
