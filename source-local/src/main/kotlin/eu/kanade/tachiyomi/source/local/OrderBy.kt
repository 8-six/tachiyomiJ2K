package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.model.Filter

internal class OrderBy(
    strings: LocalSourceStrings,
    selection: Filter.Sort.Selection,
) : Filter.Sort(strings.orderBy, arrayOf(strings.orderByTitle, strings.orderByDate), selection)
