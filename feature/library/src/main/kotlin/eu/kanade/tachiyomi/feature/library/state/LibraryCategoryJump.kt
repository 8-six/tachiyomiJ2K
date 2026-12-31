package eu.kanade.tachiyomi.feature.library.state

/** How the library offers another category without scrolling to it. Stored by its place here. */
enum class LibraryCategoryJump {
    NONE,

    /** The categories in a row under the search. */
    ROW,

    /** A button over the list that opens them. */
    BUTTON,
    ;

    companion object {
        fun fromStored(value: Int): LibraryCategoryJump = entries.getOrElse(value) { NONE }
    }
}
