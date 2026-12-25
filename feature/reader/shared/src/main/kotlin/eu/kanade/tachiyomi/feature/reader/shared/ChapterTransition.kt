package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.runtime.Immutable

/** J2K's transition page: the chapter being left, the one it leads to and how many chapters lie between them. */
@Immutable
data class ChapterTransition(
    val side: TransitionSide,
    val fromTitle: String,
    val toTitle: String?,
    val missingChapters: Int,
    /** Whether the chapter ahead is saved on the device, when that differs from the one being left; else null. */
    val isTargetDownloaded: Boolean? = null,
)
