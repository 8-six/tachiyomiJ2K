package eu.kanade.tachiyomi.feature.extensions.state

import java.util.Locale

/** What narrows and orders the list: the search, the filter menu and the languages the user reads. */
data class ExtensionListFilter(
    val query: String = "",
    val kind: KindFilter = KindFilter.ALL,
    val isShowingNsfw: Boolean = true,
    val order: InstalledOrder = InstalledOrder.NAME,
    /** The languages listed before the rest. */
    val firstLanguages: Set<String> = emptySet(),
    val choices: ExtensionChoices = ExtensionChoices(),
    val locale: Locale = Locale.getDefault(),
)

internal fun ExtensionListFilter.accepts(extension: ExtensionInfo): Boolean =
    accepts(name = extension.name, kind = extension.kind, isNsfw = extension.isNsfw)

internal fun ExtensionListFilter.accepts(source: MissingSource): Boolean =
    accepts(name = source.name, kind = source.kind, isNsfw = source.isNsfw)

private fun ExtensionListFilter.accepts(
    name: String,
    kind: ExtensionKind,
    isNsfw: Boolean,
): Boolean =
    this.kind.accepts(kind) &&
        (isShowingNsfw || !isNsfw) &&
        (query.isBlank() || name.contains(query.trim(), ignoreCase = true))
