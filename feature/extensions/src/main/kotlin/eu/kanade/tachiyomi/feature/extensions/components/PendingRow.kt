package eu.kanade.tachiyomi.feature.extensions.components

import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.MissingSource

/** One row of what waits for the user. */
internal sealed interface PendingRow {
    val key: String

    /** The row two or more updates share. */
    data object Updates : PendingRow {
        override val key = "updates"
    }

    data class Extension(
        val extension: ExtensionInfo,
    ) : PendingRow {
        override val key = "pending/${extension.id}"
    }

    data class Missing(
        val source: MissingSource,
    ) : PendingRow {
        override val key = "missing/${source.id}"
    }
}

// One update needs no row that opens to show it.
internal fun ExtensionGroups.pendingRows(isShowingUpdates: Boolean): List<PendingRow> =
    buildList {
        if (updates.size > 1) add(PendingRow.Updates)
        if (updates.size == 1 || isShowingUpdates) addAll(updates.map(PendingRow::Extension))

        addAll(untrusted.map(PendingRow::Extension))
        addAll(missing.map(PendingRow::Missing))
    }
