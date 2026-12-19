package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.FlashColor

/** One flash of J2K's e-ink page change flash; [id] makes flashes of the same colour distinct. */
data class ReaderFlash(
    val id: Long,
    val color: FlashColor,
    val durationMillis: Int,
)
