package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The J2K preferences the Recents screen reads, taken together so one change rebuilds once. */
internal data class RecentsSettings(
    val kindFilter: RecentsKindFilter,
    val isTitleFirst: Boolean,
    val isUniformCovers: Boolean,
    val isOutlineOnCovers: Boolean = true,
    val isRemoveButtonShown: Boolean,
    val isReadShown: Boolean,
)

internal fun Preferences.recentsSettings(): Flow<RecentsSettings> =
    combine(
        flow = recentsContentType().changes(),
        flow2 = showTitleFirstInRecents().changes(),
        flow3 = showRecentsRemHistory().changes(),
        flow4 = showReadInAllRecents().changes(),
        flow5 = uniformGrid().changes(),
    ) { kind, titleFirst, showRemove, showRead, isUniform ->
        RecentsSettings(
            kindFilter = RecentsKindFilter.fromPreference(kind),
            isTitleFirst = titleFirst,
            isUniformCovers = isUniform,
            isRemoveButtonShown = showRemove,
            isReadShown = showRead,
        )
    }.combine(outlineOnCovers().changes()) { settings, isOutlined ->
        settings.copy(isOutlineOnCovers = isOutlined)
    }
