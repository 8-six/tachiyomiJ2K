package eu.kanade.tachiyomi.feature.browse.state

/** The extension API's tri-state: ignored, included or excluded, in its stored order. */
enum class TriStateValue {
    IGNORE,
    INCLUDE,
    EXCLUDE,
    ;

    /** The next state a tap moves to, as J2K's filter sheet cycles it. */
    fun next(): TriStateValue = entries[(ordinal + 1) % entries.size]
}
