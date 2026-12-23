package eu.kanade.tachiyomi.feature.manga.components

import android.net.Uri
import androidx.compose.runtime.Immutable

/** What the details' cover does: a tap opens it whole, a long press offers J2K's copy and paste. */
@Immutable
internal data class EntryCoverActions(
    val onOpen: () -> Unit = {},
    val onCopy: () -> Unit = {},
    /** Takes the clipboard's picture as the cover; null outside the library, as in J2K. */
    val onPaste: ((Uri) -> Unit)? = null,
    /** Hears the cover's color each time it loads; null while the color is not wanted. */
    val onAccent: ((Int?) -> Unit)? = null,
)
