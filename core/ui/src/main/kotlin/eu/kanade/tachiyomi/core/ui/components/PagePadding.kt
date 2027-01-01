package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection

/** A page that scrolls under its top bar: it shows through the system's buttons and ends above them. */
@Composable
fun Modifier.tachiPageScroll(padding: PaddingValues): Modifier =
    fillMaxSize()
        .padding(padding.withoutBottom())
        .verticalScroll(rememberScrollState())
        .padding(padding.onlyBottom())

/** The room of a page's bars but the one at the bottom, for a list that takes it as [onlyBottom] content padding. */
@Composable
@ReadOnlyComposable
fun PaddingValues.withoutBottom(): PaddingValues {
    val direction = LocalLayoutDirection.current

    return PaddingValues(
        start = calculateStartPadding(direction),
        top = calculateTopPadding(),
        end = calculateEndPadding(direction),
    )
}

fun PaddingValues.onlyBottom(): PaddingValues = PaddingValues(bottom = calculateBottomPadding())
