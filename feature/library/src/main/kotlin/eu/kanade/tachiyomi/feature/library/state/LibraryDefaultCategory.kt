package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryDefaultOrder
import eu.kanade.tachiyomi.domain.library.LibraryEntry

private const val ID_SEPARATOR = "/"

/** J2K's reading of `default_manga_order`: a leading letter is a sort, anything else the ids in their order. */
internal fun defaultCategoryOrder(
    stored: String,
    entries: List<LibraryEntry>,
): LibraryDefaultOrder {
    if (stored.firstOrNull()?.isLetter() == true) return LibraryDefaultOrder(mangaSort = stored.first())

    val keys = entries.mapNotNull { entry -> entry.id?.let { id -> id to entry.key } }.toMap()
    val order = stored.ids().mapNotNull { id -> keys[id] }

    return LibraryDefaultOrder(manualOrder = order.withIndex().associate { (index, key) -> key to index })
}

/**
 * The value that keeps [keys] as the default category's order. The manga and novel libraries share J2K's preference,
 * so the other kind's ids stay behind them.
 */
internal fun LibraryUiState.storedDefaultOrder(keys: List<WorkKey>): String {
    val entries = content?.entries.orEmpty()
    val ids = entries.mapNotNull { entry -> entry.id?.let { id -> entry.key to id } }.toMap()
    val otherKind = entries.filter { entry -> entry.kind != selectedKind }.mapNotNullTo(mutableSetOf()) { it.id }
    val kept = defaultCategoryOrder.ids().filter { id -> id in otherKind }

    return (keys.mapNotNull { key -> ids[key] } + kept).distinct().joinToString(ID_SEPARATOR)
}

private fun String.ids(): List<Long> = split(ID_SEPARATOR).mapNotNull(String::toLongOrNull)
