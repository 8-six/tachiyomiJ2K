package eu.kanade.tachiyomi.ui.main.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.runtime.Composable

/** The system navigation bar's room, also while the reader has it away, so the bottom bar never moves as it returns. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun barInsets(): WindowInsets =
    NavigationBarDefaults.windowInsets.union(WindowInsets.navigationBarsIgnoringVisibility)

/** As [barInsets], for the side rail and the system bars beside it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun railInsets(): WindowInsets =
    NavigationRailDefaults.windowInsets.union(
        WindowInsets.systemBarsIgnoringVisibility.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
    )
