package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Shape

/** Something that shows over the pages during the flight of [key]'s cover. */
internal data class CoverFlightPart(
    val key: SharedCoverKey,
    val page: SharedCoverPage,
    val shape: Shape,
    /** From 0 to [ARRIVED] as the cover's page comes in; null for what lies over a cover and stays in its place. */
    val arrival: State<Float>?,
)

/** Large, so the spring stops within a thousandth of the way and not a hundredth, which is seen as a jump. */
internal const val ARRIVED = 10f
