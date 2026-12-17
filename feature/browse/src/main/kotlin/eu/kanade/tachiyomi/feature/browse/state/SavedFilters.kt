package eu.kanade.tachiyomi.feature.browse.state

/** The filters of [this] that differ from [defaults], compared by position as J2K's `diffFromDefault` does. */
internal fun List<SourceFilter>.diffFrom(defaults: List<SourceFilter>): List<SavedFilter> =
    mapIndexedNotNull { index, filter -> filter.savedAgainst(defaults.getOrNull(index)) }

/**
 * J2K's `applyTo`: puts remembered filters onto [filters], which may be another source's. Each filter goes to the one
 * with its name and kind; unless [isStrict], a close name, then any filter that offers its value, is tried next.
 */
internal fun List<SavedFilter>.applyTo(
    filters: List<SourceFilter>,
    isStrict: Boolean,
): Pair<List<SourceFilter>, FilterApplyResult> {
    if (isEmpty()) return filters to FilterApplyResult.ALL

    val working = filters.toMutableList()
    val applied = count { saved -> working.apply(saved = saved, isStrict = isStrict) }
    val result =
        when (applied) {
            size -> FilterApplyResult.ALL
            0 -> FilterApplyResult.NONE
            else -> FilterApplyResult.SOME
        }

    return working to result
}

private fun MutableList<SourceFilter>.apply(
    saved: SavedFilter,
    isStrict: Boolean,
): Boolean {
    val exact = indexOfFirst { filter -> filter.name.equals(saved.name, ignoreCase = true) && saved.fits(filter) }
    val exactFilter = getOrNull(exact)?.let(saved::exactlyOnto)

    return when {
        exactFilter != null -> {
            this[exact] = exactFilter
            true
        }

        isStrict -> {
            false
        }

        else -> {
            applyLoosely(saved)
        }
    }
}

private fun MutableList<SourceFilter>.applyLoosely(saved: SavedFilter): Boolean {
    val loose = indexOfFirst { filter -> filter.name.looselyMatches(saved.name) && saved.looselyFits(filter) }
    val looseFilter = getOrNull(loose)?.let(saved::looselyOnto)

    return when {
        looseFilter != null -> {
            this[loose] = looseFilter
            true
        }

        saved is SavedFilter.Group -> {
            saved.children.isNotEmpty() &&
                saved.children.all { child -> child.anyValue?.let { value -> applyAnywhere(value) } == true }
        }

        else -> {
            saved.anyValue?.let { value -> applyAnywhere(value, (saved as? SavedFilter.Sort)?.isAscending) } == true
        }
    }
}

// The last resort, as J2K matches a work's tags: any filter that offers the value, whatever its name.
private fun MutableList<SourceFilter>.applyAnywhere(
    value: String,
    isAscending: Boolean? = null,
): Boolean {
    for ((index, filter) in withIndex()) {
        val updated =
            when (filter) {
                is SourceFilter.CheckBox -> {
                    filter.copy(isChecked = true).takeIf { filter.name.looselyMatches(value) }
                }

                is SourceFilter.TriState -> {
                    filter.included().takeIf { filter.name.looselyMatches(value) }
                }

                is SourceFilter.Text, is SourceFilter.Header, is SourceFilter.Separator -> {
                    null
                }

                is SourceFilter.Select, is SourceFilter.Sort, is SourceFilter.Group -> {
                    filter
                        .withValue(value, isAscending)
                }
            }

        if (updated != null) {
            this[index] = updated

            return true
        }
    }

    return false
}

private fun SourceFilter.Sort.savedSort(default: SourceFilter.Sort?): SavedFilter? {
    val picked = selection
    val value = picked?.let { options.getOrNull(it.index) }

    return if (picked == null || value == null || picked == default?.selection) {
        null
    } else {
        SavedFilter.Sort(name = name, value = value, isAscending = picked.isAscending)
    }
}

private fun SourceFilter.savedAgainst(default: SourceFilter?): SavedFilter? =
    when (this) {
        is SourceFilter.CheckBox -> {
            SavedFilter.CheckBox(name, isChecked).takeIf { isChecked != (default as? SourceFilter.CheckBox)?.isChecked }
        }

        is SourceFilter.TriState -> {
            SavedFilter.TriState(name, state.ordinal).takeIf { state != (default as? SourceFilter.TriState)?.state }
        }

        is SourceFilter.Text -> {
            SavedFilter.Text(name, text).takeIf { text != (default as? SourceFilter.Text)?.text }
        }

        is SourceFilter.Select -> {
            val value = options.getOrNull(selected)

            if (value == null || selected == (default as? SourceFilter.Select)?.selected) {
                null
            } else {
                SavedFilter.Select(name = name, value = value)
            }
        }

        is SourceFilter.Sort -> {
            savedSort(default = default as? SourceFilter.Sort)
        }

        is SourceFilter.Group -> {
            val defaults = (default as? SourceFilter.Group)?.children.orEmpty()

            children.diffFrom(defaults).takeIf { it.isNotEmpty() }?.let { changed -> SavedFilter.Group(name, changed) }
        }

        is SourceFilter.Header, is SourceFilter.Separator -> {
            null
        }
    }
