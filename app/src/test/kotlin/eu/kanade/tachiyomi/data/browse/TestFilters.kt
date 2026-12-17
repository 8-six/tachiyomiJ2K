package eu.kanade.tachiyomi.data.browse

import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList

/**
 * One filter of each kind, with the defaults a fresh `getFilterList()` returns. The API's filter kinds are abstract,
 * so each is an anonymous subclass, as extensions declare them.
 */
internal fun testFilterList(): FilterList =
    FilterList(
        Filter.Header("Note"),
        Filter.Separator(),
        object : Filter.Text("Author") {},
        object : Filter.CheckBox("Completed") {},
        object : Filter.TriState("Adult") {},
        object : Filter.Select<String>("Year", arrayOf("2024", "2025"), state = 1) {},
        object : Filter.Sort("Order", arrayOf("Name", "Date"), Selection(index = 1, ascending = false)) {},
        object : Filter.Group<Filter<*>>(
            "Genres",
            listOf(object : Filter.TriState("Action") {}, object : Filter.CheckBox("Drama") {}),
        ) {},
    )
