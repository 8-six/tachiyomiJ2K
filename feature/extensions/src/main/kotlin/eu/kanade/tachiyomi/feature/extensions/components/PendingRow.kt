package eu.kanade.tachiyomi.feature.extensions.components

import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.MissingSource

/** One row of what waits for the user. */
internal sealed interface PendingRow {
    val key: String

    /** The row of the updates opened it. */
    val isOpened: Boolean get() = false

    /** The row two or more updates share. */
    data object Updates : PendingRow {
        override val key = "updates"
    }

    data class Extension(
        val extension: ExtensionInfo,
        override val isOpened: Boolean = false,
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
        val isStacked = updates.size > 1

        if (isStacked) add(PendingRow.Updates)

        if (!isStacked || isShowingUpdates) {
            addAll(updates.map { update -> PendingRow.Extension(extension = update, isOpened = isStacked) })
        }

        addAll(untrusted.map { extension -> PendingRow.Extension(extension) })
        addAll(missing.map(PendingRow::Missing))
    }
