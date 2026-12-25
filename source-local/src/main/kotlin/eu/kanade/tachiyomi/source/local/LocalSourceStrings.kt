package eu.kanade.tachiyomi.source.local

/** Texts the source shows, translated by the app. [name] is asked for each time, as the language can change. */
data class LocalSourceStrings(
    val name: () -> String = { "Local source" },
    val orderBy: String = "Order by",
    val orderByTitle: String = "Title",
    val orderByDate: String = "Date",
    val novelSection: (Int) -> String = { number -> "Section $number" },
    val unreadableBook: (String) -> String = { book ->
        "Cannot read $book. Check that the file is complete, then refresh."
    },
) {
    val sourceName: String
        get() = name()
}
