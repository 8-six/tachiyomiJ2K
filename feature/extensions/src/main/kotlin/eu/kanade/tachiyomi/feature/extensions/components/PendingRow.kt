package eu.kanade.tachiyomi.feature.extensions.components

import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.MissingSource

/** One row of what waits for the user. */
internal sealed interface PendingRow {
    val key: String

    data class Untrusted(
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

internal fun ExtensionGroups.pendingRows(): List<PendingRow> =
    untrusted.map(PendingRow::Untrusted) + missing.map(PendingRow::Missing)
