package eu.kanade.tachiyomi.feature.library.categories

/** What a press on the categories list asks for. */
internal sealed interface CategoryAction {
    data object Create : CategoryAction

    data class Edit(
        val id: Long,
    ) : CategoryAction

    data class Delete(
        val id: Long,
    ) : CategoryAction

    data class Reorder(
        val ids: List<Long>,
    ) : CategoryAction
}
