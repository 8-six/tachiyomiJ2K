package eu.kanade.tachiyomi.core.track.metadata

/**
 * Tells the front covers, which a work can be known by, from the other pictures a tracker keeps next to them: back
 * covers, spines, posters. Only what the tracker says counts, so a picture it says nothing about is taken as a front.
 */
internal object CoverFront {
    private val FrontTypes = setOf("front", "cover", "volume", "season", "chapter")
    private val OtherSide =
        Regex("""\b(back|rear|reverse|spine|obi|slipcase|dust ?jacket)\b""", RegexOption.IGNORE_CASE)

    fun isShownBy(
        type: String?,
        note: String?,
    ): Boolean {
        val isFrontType = type.isNullOrBlank() || type.trim().lowercase() in FrontTypes

        return isFrontType && (note == null || !OtherSide.containsMatchIn(note))
    }
}
