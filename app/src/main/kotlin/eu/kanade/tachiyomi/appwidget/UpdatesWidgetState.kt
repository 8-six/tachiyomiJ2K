package eu.kanade.tachiyomi.appwidget

/** What the updates widget draws: J2K's lock message, or the covers of the works updated last (none when empty). */
sealed interface UpdatesWidgetState {
    data object Locked : UpdatesWidgetState

    data class Covers(
        val cells: List<UpdatesWidgetCell>,
    ) : UpdatesWidgetState
}
