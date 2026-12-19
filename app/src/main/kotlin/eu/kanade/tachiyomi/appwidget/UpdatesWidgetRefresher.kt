package eu.kanade.tachiyomi.appwidget

/** Redraws every updates widget on the home screen; nothing happens when none is placed. */
fun interface UpdatesWidgetRefresher {
    suspend fun refresh()
}
