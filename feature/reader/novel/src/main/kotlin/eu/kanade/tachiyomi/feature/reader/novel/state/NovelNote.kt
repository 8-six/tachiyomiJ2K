package eu.kanade.tachiyomi.feature.reader.novel.state

/** A note as stored: trimmed, and null when nothing is left. */
internal fun cleanNote(note: String?): String? = note?.trim().takeUnless { trimmed -> trimmed.isNullOrEmpty() }
