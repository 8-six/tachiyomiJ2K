package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.Work as WorkRow

/** What a row has only once its details arrived: one left by browsing takes it from the backup. */
internal data class RestoredSourceState(
    val status: Long,
    val lastUpdate: Long,
    val updateStrategy: Long,
)

internal fun WorkRow.sourceState(): RestoredSourceState =
    RestoredSourceState(status = status, lastUpdate = last_update, updateStrategy = update_strategy)

internal fun WorkMetadata.sourceState(): RestoredSourceState =
    RestoredSourceState(status = status.toLong(), lastUpdate = lastUpdate, updateStrategy = updateStrategy.toLong())
