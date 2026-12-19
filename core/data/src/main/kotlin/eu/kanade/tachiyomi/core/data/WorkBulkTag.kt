package eu.kanade.tachiyomi.core.data

/** A tag every picked work carries; [isCustom] when the user added it to all of them over the source. */
data class WorkBulkTag(
    val name: String,
    val isCustom: Boolean = false,
)
