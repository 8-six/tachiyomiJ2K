package eu.kanade.tachiyomi.core.data

private const val EMPTY_MEMO = "{}"

/** This stored memo, or [other] when nothing was ever kept here. */
internal fun String.orMemo(other: String?): String = if (this == EMPTY_MEMO) other ?: this else this
