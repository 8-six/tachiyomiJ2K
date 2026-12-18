package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field

/**
 * J2K's `TrackMetadataSync.apply` without the cover: the user's edits of a work once a tracker's details are laid
 * over them. With [isOverwriting] false only details the user didn't edit are replaced; a detail equal to what the
 * work shows already isn't a change.
 */
internal class MetadataEdits(
    private val settings: TrackMetadataSettings,
    private val isOverwriting: Boolean,
) {
    /** The new edits and the details that changed, given the source's [title] and [source] details. */
    fun edit(
        metadata: TrackWorkMetadata,
        edits: WorkCustomInfo,
        title: String,
        source: WorkMetadata,
    ): Pair<WorkCustomInfo, Set<Field>> {
        val changed = mutableSetOf<Field>()

        fun text(
            field: Field,
            incoming: String?,
            edited: String?,
            original: String?,
        ): String? =
            replacement(incoming = incoming, edited = edited, original = original)
                ?.also { changed += field }
                ?: edited

        val description =
            MetadataApply.description(
                description = metadata.description,
                alternativeTitles = metadata.alternativeTitles,
                appendAlternativeTitles = settings.isAppendingAlternativeTitles,
            )
        val tags =
            tags(metadata = metadata, edited = edits.genres, original = source.genres)?.also {
                changed += Field.TAGS
            }

        val status = status(incoming = metadata.status, edited = edits.status, original = source.status)

        if (status != null) changed += Field.STATUS

        val info =
            edits.copy(
                title = text(field = Field.TITLE, incoming = metadata.title, edited = edits.title, original = title),
                author =
                    text(
                        field = Field.AUTHORS,
                        incoming = metadata.authors,
                        edited = edits.author,
                        original = source.author,
                    ),
                artist =
                    text(
                        field = Field.ARTISTS,
                        incoming = metadata.artists,
                        edited = edits.artist,
                        original = source.artist,
                    ),
                description =
                    text(
                        field = Field.DESCRIPTION,
                        incoming = description,
                        edited = edits.description,
                        original = source.description,
                    ),
                genres = tags ?: edits.genres,
                status = status ?: edits.status,
            )

        return info to changed
    }

    private fun replacement(
        incoming: String?,
        edited: String?,
        original: String?,
    ): String? {
        val value = incoming?.run { trim().takeIf { it.isNotEmpty() } }

        return value?.takeIf { (isOverwriting || edited == null) && it != edited ?: original }
    }

    private fun tags(
        metadata: TrackWorkMetadata,
        edited: List<String>?,
        original: List<String>,
    ): List<String>? {
        val existing = edited ?: original
        val merged =
            MetadataApply.mergeTags(
                existing = existing,
                incoming = metadata.tags,
                seriesType = metadata.seriesType,
                mode = settings.tagsMode,
                addSeriesTypeTag = settings.isAddingSeriesTypeTag,
            )
        val isAllowed = Field.TAGS in settings.fields && (isOverwriting || edited == null)

        return merged?.takeIf { isAllowed && it != existing }
    }

    private fun status(
        incoming: Int?,
        edited: Int?,
        original: Int,
    ): Int? = incoming?.takeIf { (isOverwriting || edited == null) && it != edited ?: original }
}
