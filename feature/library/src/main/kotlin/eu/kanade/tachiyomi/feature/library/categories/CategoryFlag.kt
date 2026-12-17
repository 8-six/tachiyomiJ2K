package eu.kanade.tachiyomi.feature.library.categories

/** How one category takes part in a library-wide rule, as J2K's three-state boxes show it. */
enum class CategoryFlag {
    /** Not named either way; the rule's own setting decides. */
    DEFAULT,

    /** Named in the rule's include list. */
    INCLUDED,

    /** Named in the rule's exclude list. */
    EXCLUDED,
}

/** The state a tap moves to: not set, then included, then excluded. */
internal fun CategoryFlag.next(): CategoryFlag =
    when (this) {
        CategoryFlag.DEFAULT -> CategoryFlag.INCLUDED
        CategoryFlag.INCLUDED -> CategoryFlag.EXCLUDED
        CategoryFlag.EXCLUDED -> CategoryFlag.DEFAULT
    }
