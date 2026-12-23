package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.Modifier

/**
 * The [FoldSides] of the row that takes [modifier], or null while no fold crosses it. [modifier] tells where the row
 * is, since a rail or a cutout can move it from the window's edge.
 */
data class TrackedFold(
    val sides: FoldSides?,
    val modifier: Modifier,
)
