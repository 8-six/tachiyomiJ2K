package eu.kanade.tachiyomi.ui.start

import androidx.compose.runtime.Immutable

/** Immutable state of the start screen. */
@Immutable
data class StartUiState(
    val sections: List<StartSection> = StartSection.entries,
    val selected: StartSection? = null,
)

/** Pure reducer: the only place where [StartUiState] changes. */
fun StartUiState.reduce(event: StartEvent): StartUiState =
    when (event) {
        is StartEvent.SectionClicked -> copy(selected = event.section.takeUnless { it == selected })
    }
