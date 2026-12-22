package eu.kanade.tachiyomi.ui.main

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect

/** Rebuilds the activity when the display size picked in Appearance changes. */
@Composable
internal fun DisplayScaleEffect(percent: Int) {
    val activity = LocalActivity.current

    SideEffect(percent) {
        activity?.let { DisplayScale.recreateIfNeeded(activity = it, percent = percent) }
    }
}
