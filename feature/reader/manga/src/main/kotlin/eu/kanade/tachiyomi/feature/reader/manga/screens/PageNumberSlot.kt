package eu.kanade.tachiyomi.feature.reader.manga.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.feature.reader.manga.components.PageNumberLabel
import eu.kanade.tachiyomi.feature.reader.manga.components.pageNumberInsets
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState

/** The page number at the bottom of the page, whose room [bars] keeps for the notices above it. */
@Composable
internal fun BoxScope.PageNumberSlot(
    state: MangaReaderUiState,
    isVisible: Boolean,
    bars: ReaderBarSize,
) {
    SideEffect { if (!isVisible) bars.numberHeight = 0 }

    AnimatedVisibility(
        visible = isVisible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
    ) {
        PageNumberLabel(
            state = state,
            modifier =
                Modifier
                    .onSizeChanged { size -> bars.numberHeight = size.height }
                    .windowInsetsPadding(pageNumberInsets(state))
                    .padding(LocalTachiSpacing.current.small),
        )
    }
}
