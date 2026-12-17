package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The order on screen: [saved] until a drag or a move changes it, then the new one until the save comes back. */
@Stable
internal class CategoryOrder(
    private val saved: CategoryRows,
) {
    var rows by mutableStateOf(saved.items)
        private set

    /** Puts the row [from] where the row [to] is, during a drag. */
    fun trade(
        from: Long,
        to: Long,
    ) {
        rows =
            rows.moving(
                from = rows.indexOfFirst { row -> row.id == from },
                to = rows.indexOfFirst { row -> row.id == to },
            )
    }

    /** Moves the row at [index] to [to] and returns the ids to save, or null when nothing changed. */
    fun move(
        index: Int,
        to: Int,
    ): List<Long>? {
        rows = rows.moving(from = index, to = to)

        return drop()
    }

    /** The ids to save after a drag, or null when the order is the saved one. */
    fun drop(): List<Long>? = rows.takeIf { it != saved.items }?.map { row -> row.id }

    fun cancel() {
        rows = saved.items
    }
}

internal fun List<CategoryRow>.moving(
    from: Int,
    to: Int,
): List<CategoryRow> {
    if (from !in indices || to !in indices || from == to) return this

    return toMutableList().apply { add(to, removeAt(from)) }
}
