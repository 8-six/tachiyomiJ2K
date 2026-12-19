package eu.kanade.tachiyomi.appwidget

import eu.kanade.tachiyomi.core.domain.WorkKey

/** One cover of the updates widget: the work it opens and the cover it shows. */
data class UpdatesWidgetCell(
    val key: WorkKey,
    val title: String,
    val coverUrl: String?,
)
