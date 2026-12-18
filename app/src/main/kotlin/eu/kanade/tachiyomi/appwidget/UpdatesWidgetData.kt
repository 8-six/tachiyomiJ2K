package eu.kanade.tachiyomi.appwidget

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The widget's state with the covers already decoded, since a widget cannot load images itself. */
@Immutable
data class UpdatesWidgetData(
    val state: UpdatesWidgetState,
    val covers: Map<WorkKey, Bitmap> = emptyMap(),
)
