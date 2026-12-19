package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

@Composable
internal fun tachiEntryDecorators(): List<NavEntryDecorator<NavKey>> =
    listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
    )

internal val FadeSpec: AnimatedContentTransitionScope<*>.() -> ContentTransform = { FadeThrough }

// Sliding or fading two full screens makes the render thread draw each into an offscreen layer (28 ms on the Moto G53),
// so the screens switch at once; the cover's container transform already carries the eye.
internal val FadeThrough: ContentTransform =
    EnterTransition.None togetherWith ExitTransition.None
