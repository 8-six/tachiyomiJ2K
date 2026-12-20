package eu.kanade.tachiyomi.feature.library.state

/**
 * The seven J2K filter groups in the order `filter_order` stores them. `m` is the series type group,
 * which sits outside [LibraryFilterGroup] because it offers one chip per available type.
 */
enum class LibraryFilterItem(
    val code: Char,
    val group: LibraryFilterGroup?,
) {
    UNREAD_PROGRESS('u', LibraryFilterGroup.UNREAD_PROGRESS),
    UNREAD('r', LibraryFilterGroup.UNREAD),
    DOWNLOADED('d', LibraryFilterGroup.DOWNLOADED),
    COMPLETED('c', LibraryFilterGroup.COMPLETED),
    SERIES_TYPE('m', null),
    BOOKMARKED('b', LibraryFilterGroup.BOOKMARKED),
    TRACKED('t', LibraryFilterGroup.TRACKED),
    ;

    companion object {
        val DEFAULT_ORDER: List<LibraryFilterItem> = entries.toList()
    }
}

/** Keeps the stored order, dropping unknown letters and appending every missing group as J2K does. */
internal fun filterOrderFromStored(value: String): List<LibraryFilterItem> {
    val known =
        value.mapNotNull { char -> LibraryFilterItem.entries.firstOrNull { item -> item.code == char } }.distinct()

    return known + LibraryFilterItem.entries.filterNot { item -> item in known }
}

internal fun filterOrderToStored(order: List<LibraryFilterItem>): String =
    order.distinct().joinToString(separator = "") { item -> item.code.toString() }

internal fun List<LibraryFilterItem>.moved(
    from: Int,
    to: Int,
): List<LibraryFilterItem> {
    if (from !in indices || to !in indices || from == to) return this

    return toMutableList().apply { add(to, removeAt(from)) }
}
