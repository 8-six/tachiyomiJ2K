package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The trackers as listed: [saved] until a drag or a move changes them, then the new order until it is saved. */
@Stable
internal class TrackerOrder(
    private val saved: List<FieldTracker>,
) {
    var rows by mutableStateOf(saved)
        private set

    /** Puts the tracker [from] where the tracker [to] is, during a drag. */
    fun trade(
        from: String,
        to: String,
    ) {
        move(index = rows.indexOfFirst { it.key == from }, to = rows.indexOfFirst { it.key == to })
    }

    /** Moves the tracker at [index] to [to]; a place outside the list changes nothing. */
    fun move(
        index: Int,
        to: Int,
    ) {
        if (index in rows.indices && to in rows.indices) {
            rows = rows.toMutableList().apply { add(to, removeAt(index)) }
        }
    }

    fun cancel() {
        rows = saved
    }
}
