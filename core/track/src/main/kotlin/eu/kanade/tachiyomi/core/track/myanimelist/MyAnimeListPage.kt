package eu.kanade.tachiyomi.core.track.myanimelist

import kotlinx.serialization.Serializable

/** A page of search results or of the user's list. */
@Serializable
internal data class MyAnimeListPage(
    val data: List<Entry>,
    val paging: Paging = Paging(),
) {
    @Serializable
    data class Entry(
        val node: Node,
    )

    @Serializable
    data class Node(
        val id: Long,
        val title: String,
    )

    /** [next] is the address of the next page, absent on the last one. */
    @Serializable
    data class Paging(
        val next: String? = null,
    )
}
