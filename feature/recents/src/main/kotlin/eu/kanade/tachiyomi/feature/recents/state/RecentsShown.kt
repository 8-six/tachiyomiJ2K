package eu.kanade.tachiyomi.feature.recents.state

/** What the list of Recents can show. [stored] names it in `recents_hidden_content`. */
enum class RecentsShown(
    val stored: String,
) {
    NEW_CHAPTERS("new_chapters"),
    READ("read"),
    UPCOMING("upcoming"),
    ADDED("added"),
    ;

    companion object {
        /** What is left when [hidden] is taken out; everything while nothing was hidden. */
        fun without(hidden: Set<String>): Set<RecentsShown> =
            entries.filterNotTo(mutableSetOf()) { shown -> shown.stored in hidden }
    }
}
