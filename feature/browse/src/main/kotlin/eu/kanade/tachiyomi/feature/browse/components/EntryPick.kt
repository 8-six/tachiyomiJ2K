package eu.kanade.tachiyomi.feature.browse.components

/** What a long press on a result does, and whether it is picked. */
internal enum class EntryPick {
    /** Nothing is picked here: a long press adds the work to the library, or removes it. */
    UNAVAILABLE,

    OFF,

    ON,
}
