package eu.kanade.tachiyomi.feature.recents.screens

import android.annotation.SuppressLint
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

/**
 * Moves a row to its new place when the rows around it change. One that leaves goes at once: fading, it would lie under
 * the text of the rows that take its place.
 */
@SuppressLint("ModifierFactoryExtensionFunction") // The animation belongs to the scope of the item.
@Composable
@ReadOnlyComposable
internal fun LazyItemScope.rowMotion(): Modifier =
    if (LocalReduceMotion.current) Modifier else Modifier.animateItem(fadeOutSpec = null)
