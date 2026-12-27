package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.library.PublicationStatus

/** The details at least one service has another value for, as J2K's comparison lists them. */
fun EntryLookup.comparedTo(current: WorkEditFields): List<EntryCompareRow> =
    EntryCompareField.entries.mapNotNull { field ->
        val differing = offers.filter { offer -> offer.fields.differs(field = field, current = current) }

        if (differing.isEmpty()) null else EntryCompareRow(field = field, offers = differing)
    }

/** These fields with every value of [offered] over them; a detail nothing was said about stays. */
fun WorkEditFields.filledFrom(offered: EntryLookupFields): WorkEditFields =
    EntryCompareField.entries.fold(this) { filled, field -> filled.taking(field = field, offered = offered) }

/** These fields with the values of [offered] where they are empty; what the user or the source wrote stays. */
fun WorkEditFields.filledWhereEmpty(offered: EntryLookupFields): WorkEditFields =
    EntryCompareField.entries.filter(::isEmpty).fold(this) { filled, field ->
        filled.taking(field = field, offered = offered)
    }

/** These fields with only [field] taken from [offered]. */
fun WorkEditFields.taking(
    field: EntryCompareField,
    offered: EntryLookupFields,
): WorkEditFields =
    when (field) {
        EntryCompareField.TITLE -> copy(title = offered.title ?: title)
        EntryCompareField.AUTHOR -> copy(author = offered.author ?: author)
        EntryCompareField.ARTIST -> copy(artist = offered.artist ?: artist)
        EntryCompareField.DESCRIPTION -> copy(description = offered.description ?: description)
        EntryCompareField.STATUS -> copy(status = offered.status ?: status)
        EntryCompareField.TAGS -> copy(genres = offered.genres ?: genres)
    }

private fun EntryLookupFields.differs(
    field: EntryCompareField,
    current: WorkEditFields,
): Boolean = current.taking(field = field, offered = this) != current

private fun WorkEditFields.isEmpty(field: EntryCompareField): Boolean =
    when (field) {
        EntryCompareField.TITLE -> title.isBlank()
        EntryCompareField.AUTHOR -> author.isBlank()
        EntryCompareField.ARTIST -> artist.isBlank()
        EntryCompareField.DESCRIPTION -> description.isBlank()
        EntryCompareField.STATUS -> status == PublicationStatus.UNKNOWN.ordinal
        EntryCompareField.TAGS -> genres.isEmpty()
    }
