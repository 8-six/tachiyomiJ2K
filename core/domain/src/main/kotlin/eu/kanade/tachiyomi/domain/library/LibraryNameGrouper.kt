package eu.kanade.tachiyomi.domain.library

/** The groups whose names a source writes as it likes: tags and people. */
internal object LibraryNameGrouper {
    fun byTag(entries: List<LibraryEntry>): List<LibraryGroup> =
        groupsByName(
            entries = entries,
            namesOf = { entry ->
                entry.details.content.tags
                    .mapNotNull(LibraryText::nonBlank)
            },
            keyOf = { name -> LibraryGroupKey.Tag(name = name?.let(LibraryText::capitalizeWords)) },
            idOf = { name -> name.lowercase() },
        )

    // As in J2K, "Oda Eiichiro" and "Eiichiro Oda" are one person.
    fun byAuthor(entries: List<LibraryEntry>): List<LibraryGroup> =
        groupsByName(
            entries = entries,
            namesOf = { entry ->
                val credits = entry.details.credits

                LibraryText.personNames(author = credits.author, artist = credits.artist)
            },
            keyOf = { name -> LibraryGroupKey.Author(name = name) },
            idOf = { name ->
                val words = name.lowercase().split(" ")

                minOf(a = words.joinToString(" "), b = words.reversed().joinToString(" "))
            },
        )

    // Names that differ only in how a source writes them are one group, under the spelling most works have.
    private fun groupsByName(
        entries: List<LibraryEntry>,
        namesOf: (LibraryEntry) -> List<String>,
        keyOf: (String?) -> LibraryGroupKey,
        idOf: (String) -> String,
    ): List<LibraryGroup> {
        val spellings =
            entries
                .flatMap(namesOf)
                .groupBy(idOf)
                .mapValues { (_, names) -> commonSpelling(names) }

        return groupedBy(entries) { entry ->
            namesOf(entry).map { name -> keyOf(spellings[idOf(name)]) }.ifEmpty { listOf(keyOf(null)) }
        }.sortedWith(
            compareByName { key -> (key as? LibraryGroupKey.Tag)?.name ?: (key as? LibraryGroupKey.Author)?.name },
        )
    }

    private fun commonSpelling(names: List<String>): String {
        val counts = names.groupingBy { name -> name }.eachCount()

        return counts.entries
            .sortedWith(compareBy({ (_, count) -> -count }, { (name, _) -> name }))
            .first()
            .key
    }
}
