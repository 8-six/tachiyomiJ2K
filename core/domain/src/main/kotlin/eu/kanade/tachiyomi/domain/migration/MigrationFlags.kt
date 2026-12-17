package eu.kanade.tachiyomi.domain.migration

/**
 * The data a migration carries to the destination, J2K's pre-migration checkboxes. History and downloads are
 * Tachi's own boxes; J2K moved history with chapters and never moved downloaded files (D-63).
 */
data class MigrationFlags(
    val hasChapters: Boolean = true,
    val hasHistory: Boolean = true,
    val hasCategories: Boolean = true,
    val hasTracking: Boolean = true,
    val hasCustomInfo: Boolean = true,
    val hasDownloads: Boolean = true,
) {
    /** The `migrate_flags` value: J2K's four bits, Tachi's two and a marker that tells the two formats apart. */
    fun toBits(): Int {
        var bits = TACHI_FORMAT

        if (hasChapters) bits = bits or CHAPTERS
        if (hasCategories) bits = bits or CATEGORIES
        if (hasTracking) bits = bits or TRACK
        if (hasCustomInfo) bits = bits or CUSTOM_INFO
        if (hasHistory) bits = bits or HISTORY
        if (hasDownloads) bits = bits or DOWNLOADS

        return bits
    }

    companion object {
        private const val CHAPTERS = 0b0001
        private const val CATEGORIES = 0b0010
        private const val TRACK = 0b0100
        private const val CUSTOM_INFO = 0b1000
        private const val HISTORY = 0b1_0000
        private const val DOWNLOADS = 0b10_0000
        private const val TACHI_FORMAT = 1 shl 30

        /** Every box off: the source moves with nothing but its library entry. */
        val NONE =
            MigrationFlags(
                hasChapters = false,
                hasHistory = false,
                hasCategories = false,
                hasTracking = false,
                hasCustomInfo = false,
                hasDownloads = false,
            )

        /**
         * Reads a stored value. A J2K value has no marker: its history followed the chapters box and it had no
         * downloads box, so downloads stay on. The J2K default, [Int.MAX_VALUE], turns every box on.
         */
        fun fromBits(bits: Int): MigrationFlags {
            val hasChapters = bits and CHAPTERS != 0
            val isTachi = bits and TACHI_FORMAT != 0

            return MigrationFlags(
                hasChapters = hasChapters,
                hasHistory = if (isTachi) bits and HISTORY != 0 else hasChapters,
                hasCategories = bits and CATEGORIES != 0,
                hasTracking = bits and TRACK != 0,
                hasCustomInfo = bits and CUSTOM_INFO != 0,
                hasDownloads = !isTachi || bits and DOWNLOADS != 0,
            )
        }
    }
}
