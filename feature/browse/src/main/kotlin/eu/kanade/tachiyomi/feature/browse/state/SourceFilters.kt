package eu.kanade.tachiyomi.feature.browse.state

/** Replaces the filter at [path] with [filter]; a path that is not in the list leaves it as it is. */
internal fun List<SourceFilter>.replaced(
    path: SourceFilterPath,
    filter: SourceFilter,
): List<SourceFilter> {
    val target = getOrNull(path.index) ?: return this
    val child = path.child

    val updated =
        when {
            child == null -> {
                filter
            }

            target is SourceFilter.Group && child in target.children.indices -> {
                target.copy(children = target.children.toMutableList().also { children -> children[child] = filter })
            }

            else -> {
                target
            }
        }

    return toMutableList().also { filters -> filters[path.index] = updated }
}
