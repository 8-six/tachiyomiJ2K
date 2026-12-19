package eu.kanade.tachiyomi.data.browse

import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.feature.browse.state.TriStateValue
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList

/** A source's filters as values the filter sheet edits. Unknown filter kinds read as headers so their order holds. */
internal fun List<Filter<*>>.toSourceFilters(): List<SourceFilter> = map { filter -> filter.toSourceFilter() }

/**
 * Writes the sheet's [filters] onto [this], a fresh copy from `getFilterList()`, by position: extension filters are
 * mutable objects that only the source knows how to read. A filter whose kind no longer matches keeps its default.
 */
internal fun FilterList.applied(filters: List<SourceFilter>): FilterList {
    applyStates(target = this, filters = filters)

    return this
}

private fun Filter<*>.toSourceFilter(): SourceFilter =
    when (this) {
        is Filter.Header -> {
            SourceFilter.Header(name)
        }

        is Filter.Separator -> {
            SourceFilter.Separator(name)
        }

        is Filter.Text -> {
            SourceFilter.Text(name = name, text = state)
        }

        is Filter.CheckBox -> {
            SourceFilter.CheckBox(name = name, isChecked = state)
        }

        is Filter.TriState -> {
            SourceFilter.TriState(name = name, state = triStateOf(state))
        }

        is Filter.Select<*> -> {
            SourceFilter
                .Select(name = name, options = values.map { value -> value?.toString().orEmpty() }, selected = state)
        }

        is Filter.Sort -> {
            SourceFilter.Sort(
                name = name,
                options = values.toList(),
                selection =
                    state?.let { selection ->
                        SourceFilter.SortSelection(selection.index, selection.ascending)
                    },
            )
        }

        is Filter.Group<*> -> {
            SourceFilter.Group(name = name, children = state.filterIsInstance<Filter<*>>().toSourceFilters())
        }
    }

private fun triStateOf(state: Int): TriStateValue =
    when (state) {
        Filter.TriState.STATE_INCLUDE -> TriStateValue.INCLUDE
        Filter.TriState.STATE_EXCLUDE -> TriStateValue.EXCLUDE
        else -> TriStateValue.IGNORE
    }

private fun applyStates(
    target: List<Filter<*>>,
    filters: List<SourceFilter>,
) {
    target.zip(filters).forEach { (filter, value) -> applyState(filter = filter, value = value) }
}

// At most one of the two matches; headers, separators and kinds that changed since the sheet read them match none.
private fun applyState(
    filter: Filter<*>,
    value: SourceFilter,
) {
    applyValue(filter = filter, value = value)
    applyChoice(filter = filter, value = value)
}

private fun applyValue(
    filter: Filter<*>,
    value: SourceFilter,
) {
    when {
        filter is Filter.Text && value is SourceFilter.Text -> {
            filter.state = value.text
        }

        filter is Filter.CheckBox && value is SourceFilter.CheckBox -> {
            filter.state = value.isChecked
        }

        filter is Filter.TriState && value is SourceFilter.TriState -> {
            filter.state = value.state.ordinal
        }
    }
}

private fun applyChoice(
    filter: Filter<*>,
    value: SourceFilter,
) {
    when {
        filter is Filter.Select<*> && value is SourceFilter.Select -> {
            filter.state = value.selected
        }

        filter is Filter.Sort && value is SourceFilter.Sort -> {
            filter.state =
                value.selection?.let { selection -> Filter.Sort.Selection(selection.index, selection.isAscending) }
        }

        filter is Filter.Group<*> && value is SourceFilter.Group -> {
            applyStates(target = filter.state.filterIsInstance<Filter<*>>(), filters = value.children)
        }
    }
}
