package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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

// Two full screens sliding over each other costs more than the Moto G53 can draw at 60 fps; the cover's container
// transform already carries the eye, so the screens only cross-fade.
internal val FadeThrough: ContentTransform =
    fadeIn(animationSpec = tween(durationMillis = 180, delayMillis = 60)) togetherWith
        fadeOut(animationSpec = tween(durationMillis = 90))
