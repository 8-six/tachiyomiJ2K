package eu.kanade.tachiyomi.ui.start

import androidx.compose.runtime.Immutable

@Immutable
data class StartUiState(
    val sections: List<StartSection> = StartSection.entries,
    val selected: StartSection? = null,
)

fun StartUiState.reduce(event: StartEvent): StartUiState =
    when (event) {
        is StartEvent.SectionClicked -> copy(selected = event.section.takeUnless { it == selected })
    }
