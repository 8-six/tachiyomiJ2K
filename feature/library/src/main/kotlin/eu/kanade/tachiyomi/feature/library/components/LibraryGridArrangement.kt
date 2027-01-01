package eu.kanade.tachiyomi.feature.library.components

/** What the grid showed last, to tell what its next change is. */
internal class LibraryGridArrangement(
    private var items: Any,
    private var folds: List<Boolean>,
) {
    var isFolding = false
        private set

    /** Takes what the grid shows now, and tells how it gets there. */
    fun changeTo(
        items: Any,
        folds: List<Boolean>,
        isReduced: Boolean,
    ): LibraryGridChange {
        val change =
            when {
                this.items != items -> LibraryGridChange.JUMP
                this.folds == folds -> LibraryGridChange.NONE
                isReduced -> LibraryGridChange.JUMP
                else -> LibraryGridChange.FOLD
            }

        this.items = items
        this.folds = folds
        isFolding = change == LibraryGridChange.FOLD

        return change
    }
}
