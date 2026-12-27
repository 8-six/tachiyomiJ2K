package eu.kanade.tachiyomi.feature.extensions.state

/** What the filter menu lists: everything, manga extensions or novel plugins. */
enum class KindFilter {
    ALL,
    MANGA,
    NOVEL,
    ;

    fun accepts(kind: ExtensionKind): Boolean =
        when (this) {
            ALL -> true
            MANGA -> kind == ExtensionKind.MANGA
            NOVEL -> kind == ExtensionKind.NOVEL
        }
}
