package eu.kanade.tachiyomi.feature.manga.state

/** What decides a read mark that can still be undone: its message goes, or its Undo is tapped. */
sealed interface EntryReadMarkEvent : EntryWorkEvent
