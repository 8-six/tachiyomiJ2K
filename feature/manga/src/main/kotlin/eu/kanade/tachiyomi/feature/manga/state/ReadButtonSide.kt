package eu.kanade.tachiyomi.feature.manga.state

import kotlin.math.roundToInt

/** Where the read button floats over the chapters. The order is the stored value. */
enum class ReadButtonSide {
    START,
    CENTER,
    END,
    ;

    companion object {
        /** The side closest to [place], where 0 is the start of the layout and the last side its end. */
        fun nearest(place: Float): ReadButtonSide = fromStored(place.roundToInt())

        fun fromStored(value: Int): ReadButtonSide =
            entries[value.coerceIn(minimumValue = 0, maximumValue = entries.lastIndex)]
    }
}
