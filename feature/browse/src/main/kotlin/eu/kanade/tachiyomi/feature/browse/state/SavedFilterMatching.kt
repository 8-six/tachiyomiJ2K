package eu.kanade.tachiyomi.feature.browse.state

// How a remembered filter finds its place among a source's filters, as J2K's SavedFilter matching does.

internal fun SavedFilter.fits(filter: SourceFilter): Boolean =
    when (this) {
        is SavedFilter.CheckBox -> filter is SourceFilter.CheckBox
        is SavedFilter.TriState -> filter is SourceFilter.TriState
        is SavedFilter.Text -> filter is SourceFilter.Text
        is SavedFilter.Select -> filter is SourceFilter.Select
        is SavedFilter.Sort -> filter is SourceFilter.Sort
        is SavedFilter.Group -> filter is SourceFilter.Group
    }

internal fun SavedFilter.looselyFits(filter: SourceFilter): Boolean =
    when (this) {
        is SavedFilter.CheckBox, is SavedFilter.TriState -> {
            filter is SourceFilter.CheckBox || filter is SourceFilter.TriState
        }

        is SavedFilter.Text, is SavedFilter.Select, is SavedFilter.Sort, is SavedFilter.Group -> {
            filter is SourceFilter.Text ||
                filter is SourceFilter.Select ||
                filter is SourceFilter.Sort ||
                filter is SourceFilter.Group
        }
    }

internal fun SavedFilter.exactlyOnto(filter: SourceFilter): SourceFilter? =
    when (this) {
        is SavedFilter.CheckBox -> {
            (filter as? SourceFilter.CheckBox)?.copy(isChecked = isChecked)
        }

        is SavedFilter.TriState -> {
            (filter as? SourceFilter.TriState)?.copy(state = triStateOf(state))
        }

        is SavedFilter.Text -> {
            (filter as? SourceFilter.Text)?.copy(text = text)
        }

        is SavedFilter.Select -> {
            val select = filter as? SourceFilter.Select
            val index = select?.options.orEmpty().indexOfFirst { option -> option.equals(value, ignoreCase = true) }

            if (select == null || index < 0) null else select.copy(selected = index)
        }

        is SavedFilter.Sort -> {
            val sort = filter as? SourceFilter.Sort
            val index = sort?.options.orEmpty().indexOfFirst { option -> option.equals(value, ignoreCase = true) }

            if (sort == null ||
                index < 0
            ) {
                null
            } else {
                sort.copy(selection = SourceFilter.SortSelection(index, isAscending))
            }
        }

        is SavedFilter.Group -> {
            (filter as? SourceFilter.Group)?.withChildren(children, isLoose = false)
        }
    }

internal fun SavedFilter.looselyOnto(filter: SourceFilter): SourceFilter? =
    when (this) {
        is SavedFilter.CheckBox -> {
            filter.checked(isChecked)
        }

        is SavedFilter.TriState -> {
            filter.checked(state == TriStateValue.INCLUDE.ordinal, triStateOf(state))
        }

        is SavedFilter.Text -> {
            (filter as? SourceFilter.Text)?.copy(text = text) ?: filter.withValue(text)
        }

        is SavedFilter.Select -> {
            filter.withValue(value)
        }

        is SavedFilter.Sort -> {
            filter.withValue(value, isAscending)
        }

        is SavedFilter.Group -> {
            if (filter is SourceFilter.Group) {
                filter.withChildren(children, isLoose = true)
            } else {
                singleIncludedName?.let { value -> filter.withValue(value) }
            }
        }
    }

internal fun SourceFilter.Group.withChildren(
    saved: List<SavedFilter>,
    isLoose: Boolean,
): SourceFilter.Group? {
    if (saved.isEmpty()) return null

    val working = children.toMutableList()
    val isEveryApplied =
        saved.all { child ->
            val exact = working.indexOfFirst { it.name.equals(child.name, ignoreCase = true) && child.fits(it) }
            val exactFilter = working.getOrNull(exact)?.let(child::exactlyOnto)
            val loose =
                if (exactFilter == null && isLoose) {
                    working.indexOfFirst { it.name.looselyMatches(child.name) && child.looselyFits(it) }
                } else {
                    -1
                }

            val looseFilter = working.getOrNull(loose)?.let(child::looselyOnto)

            when {
                exactFilter != null -> working[exact] = exactFilter
                looseFilter != null -> working[loose] = looseFilter
            }

            exactFilter != null || looseFilter != null
        }

    return if (isEveryApplied) copy(children = working) else null
}

// A check box and a tri-state stand in for each other: checked is included.
internal fun SourceFilter.checked(
    isChecked: Boolean,
    state: TriStateValue = if (isChecked) TriStateValue.INCLUDE else TriStateValue.IGNORE,
): SourceFilter? =
    when (this) {
        is SourceFilter.CheckBox -> copy(isChecked = isChecked)

        is SourceFilter.TriState -> copy(state = state)

        is SourceFilter.Header, is SourceFilter.Separator, is SourceFilter.Text, is SourceFilter.Select,
        is SourceFilter.Sort, is SourceFilter.Group,
        -> null
    }

/** Sets [value] on a filter that holds one value out of many; a group takes it as the name of a child to include. */
internal fun SourceFilter.withValue(
    value: String,
    isAscending: Boolean? = null,
): SourceFilter? =
    when (this) {
        is SourceFilter.Select -> {
            options.indexOfFirst { it.looselyMatches(value) }.takeIf { it >= 0 }?.let { index ->
                copy(selected = index)
            }
        }

        is SourceFilter.Sort -> {
            options.indexOfFirst { it.looselyMatches(value) }.takeIf { it >= 0 }?.let { index ->
                copy(selection = SourceFilter.SortSelection(index, isAscending ?: selection?.isAscending ?: true))
            }
        }

        is SourceFilter.Group -> {
            val index = children.indexOfFirst { child -> child.name.looselyMatches(value) }
            val child = children.getOrNull(index)?.checked(isChecked = true)

            child?.let { updated -> copy(children = children.replacedAt(index = index, item = updated)) }
        }

        is SourceFilter.Header, is SourceFilter.Separator, is SourceFilter.Text, is SourceFilter.CheckBox,
        is SourceFilter.TriState,
        -> {
            null
        }
    }

internal fun SourceFilter.TriState.included(): SourceFilter = copy(state = TriStateValue.INCLUDE)

internal fun triStateOf(stored: Int): TriStateValue = TriStateValue.entries.getOrElse(stored) { TriStateValue.IGNORE }

/** The one child switched on in a group, if exactly one is. */
internal val SavedFilter.Group.singleIncludedName: String?
    get() = children.mapNotNull { child -> child.includedName }.singleOrNull()

internal val SavedFilter.includedName: String?
    get() =
        when (this) {
            is SavedFilter.CheckBox -> name.takeIf { isChecked }
            is SavedFilter.TriState -> name.takeIf { state == TriStateValue.INCLUDE.ordinal }
            is SavedFilter.Text, is SavedFilter.Select, is SavedFilter.Sort, is SavedFilter.Group -> null
        }

/** The one value a remembered filter stands for, to look for anywhere in another source's filters. */
internal val SavedFilter.anyValue: String?
    get() =
        when (this) {
            is SavedFilter.CheckBox, is SavedFilter.TriState -> includedName
            is SavedFilter.Text -> text
            is SavedFilter.Select -> value
            is SavedFilter.Sort -> value
            is SavedFilter.Group -> singleIncludedName
        }

/** Case, spacing and punctuation do not count, and either may contain the other. */
internal fun String.looselyMatches(other: String): Boolean {
    val first = filter { it.isLetterOrDigit() }.lowercase()
    val second = other.filter { it.isLetterOrDigit() }.lowercase()

    return first.isNotEmpty() && second.isNotEmpty() && (first in second || second in first)
}

internal fun <T> List<T>.replacedAt(
    index: Int,
    item: T,
): List<T> = mapIndexed { position, old -> if (position == index) item else old }
