package eu.kanade.tachiyomi.core.ui.components

/**
 * What a drag does to the rows: [canTrade] tells if the first row may take the place of the second, [onMove] trades
 * them, and [onEnd] tells a drop from a cancelled drag.
 */
internal data class ReorderTrades(
    val canTrade: (from: Any, to: Any) -> Boolean,
    val onMove: (from: Any, to: Any) -> Unit,
    val onEnd: (isDropped: Boolean) -> Unit,
)
