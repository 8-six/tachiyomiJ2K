package eu.kanade.tachiyomi.core.data

/** What a work edit does to the custom cover; the source cover shows whenever none is stored. */
sealed interface CoverChange {
    data object Keep : CoverChange

    data object Remove : CoverChange

    /** New cover bytes, checked against [WorkCustomCover.MAX_BYTES] before anything is written. */
    class Replace(
        bytes: ByteArray,
    ) : CoverChange {
        val bytes: ByteArray = bytes.copyOf()
    }
}
