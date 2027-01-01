package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomEditing
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field
import java.security.MessageDigest

/**
 * Which of a work's edits came from its trackers and were not touched since. A sync saves details as the user's edits,
 * so without this a later one could not tell them apart and would leave the work with the old cover for good.
 */
internal class SyncedDetails(
    private val custom: WorkCustomEditing,
) {
    /** The details whose edit is still what the last sync wrote. */
    suspend fun untouched(key: WorkKey): Set<Field> {
        val synced = custom.synced(key)

        if (synced.isEmpty()) return emptySet()

        val edits = custom.info(key = key, withCover = Field.COVER.key in synced) ?: WorkCustomInfo()

        return Field.entries.filterTo(mutableSetOf()) { field ->
            val value = edits.valueOf(field)

            value != null && value == synced[field.key]
        }
    }

    /** Takes what the work has now in [fields] as what a sync wrote. */
    suspend fun remember(
        key: WorkKey,
        fields: Set<Field>,
    ) {
        if (fields.isEmpty()) return

        val edits = custom.info(key = key, withCover = Field.COVER in fields) ?: return
        val values = fields.mapNotNull { field -> edits.valueOf(field)?.let { value -> field.key to value } }

        custom.setSynced(key = key, values = values.toMap())
    }

    /** The [cover], or [CoverChange.Keep] when the work's custom cover is that same picture already. */
    suspend fun newCover(
        key: WorkKey,
        cover: CoverChange,
    ): CoverChange {
        val isKept = cover is CoverChange.Replace && custom.cover(key)?.contentEquals(cover.bytes) == true

        return if (isKept) CoverChange.Keep else cover
    }

    private fun WorkCustomInfo.valueOf(field: Field): String? =
        when (field) {
            Field.TITLE -> title
            Field.AUTHORS -> author
            Field.ARTISTS -> artist
            Field.DESCRIPTION -> description
            Field.COVER -> cover?.run { digest(bytes) }
            Field.TAGS -> genres?.joinToString("\n")
            Field.STATUS -> status?.toString()
        }

    private fun digest(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
}
