package eu.kanade.tachiyomi.feature.library.components

/** What the grid is changing, which decides how its items go to their new places. */
internal enum class LibraryGridChange {
    /** A work that came, left or was dragged: the others slide. */
    NONE,

    /** A category folds or unfolds: its covers fade and all that is below slides as one. */
    FOLD,

    /** Other columns, categories or works: covers that slide would fly over each other, so all jump. */
    JUMP,
}
