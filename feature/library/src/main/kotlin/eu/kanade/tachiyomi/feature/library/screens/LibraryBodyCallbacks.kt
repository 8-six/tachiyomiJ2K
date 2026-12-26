package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibrarySection

@Suppress("LongParameterList") // One callback per library action the body forwards.
@Immutable
internal data class LibraryBodyCallbacks(
    val onEvent: (LibraryEvent) -> Unit,
    val onMoveEvent: (LibraryEvent) -> Unit,
    val onEntryClick: (WorkKey) -> Unit,
    val onBrowseClick: () -> Unit,
    val onSortClick: (LibrarySection) -> Unit,
    val onStageChange: (LibraryDrawerStage) -> Unit,
    val onSheetChange: (LibrarySheet) -> Unit,
    val onDrawerHeightChange: (Int) -> Unit = {},
    val onGlobalSearch: ((String) -> Unit)? = null,
    val readingTransitionKey: (WorkKey) -> String? = { null },
)
