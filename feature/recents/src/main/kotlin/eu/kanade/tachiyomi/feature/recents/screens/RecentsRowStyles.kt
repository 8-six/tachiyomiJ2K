package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowStyle
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowStyle

/** The two row styles a Recents list draws with, one per kind of row. */
@Immutable
internal data class RecentsRowStyles(
    val history: HistoryRowStyle,
    val updates: UpdatesRowStyle,
)
