package eu.kanade.tachiyomi.feature.manga.state

/** Where the read button floats over the chapters. The order is the stored value. */
enum class ReadButtonSide {
    START,
    CENTER,
    END,
    ;

    /** One place along the layout, as J2K's category selector: 1 towards the end, -1 towards the start. */
    fun moved(step: Int): ReadButtonSide = fromStored(ordinal + step)

    companion object {
        fun fromStored(value: Int): ReadButtonSide =
            entries[value.coerceIn(minimumValue = 0, maximumValue = entries.lastIndex)]
    }
}
