package eu.kanade.tachiyomi.core.novel.document

sealed interface LinkTarget {
    data class Anchor(
        val id: String,
    ) : LinkTarget

    data class External(
        val url: String,
    ) : LinkTarget

    /**
     * A link to another document of the same book, as its HTML writes it (`s2.xhtml#n1`), for chapters read without a
     * web address, such as EPUB sections. The reader resolves it against the chapter's own path.
     */
    data class Relative(
        val href: String,
    ) : LinkTarget
}
