package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance

/** The search card of the main tabs. Pure black turns `surfaceContainer` into the background, so it goes higher. */
@Composable
@ReadOnlyComposable
fun tachiSearchCardColor(): Color {
    val scheme = MaterialTheme.colorScheme

    return if (LocalTachiAppearance.current.isAmoled) scheme.surfaceContainerHighest else scheme.surfaceContainer
}
