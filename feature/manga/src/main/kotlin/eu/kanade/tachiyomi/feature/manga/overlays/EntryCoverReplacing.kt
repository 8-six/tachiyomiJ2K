package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverOffers

/** How the full cover of a library work can be replaced: by a picture of the user's or by an offered cover. */
@Immutable
internal data class EntryCoverReplacing(
    /** Picks a picture on the phone. */
    val onReplace: () -> Unit,
    val offers: EntryCoverOffers,
    /** The source's own cover, first in the strip. */
    val sourceModel: Any?,
    val isSourceShown: Boolean,
    val onEvent: (EntryCoverEvent) -> Unit,
)
