package eu.kanade.tachiyomi.source.local

/** Texts the source shows. The app passes its translated strings. */
data class LocalSourceStrings(
    val sourceName: String = "Local source",
    val orderBy: String = "Order by",
    val orderByTitle: String = "Title",
    val orderByDate: String = "Date",
    val novelSection: (Int) -> String = { number -> "Section $number" },
    val unreadableBook: (String) -> String = { name ->
        "Cannot read $name. Check that the file is complete, then refresh."
    },
)
