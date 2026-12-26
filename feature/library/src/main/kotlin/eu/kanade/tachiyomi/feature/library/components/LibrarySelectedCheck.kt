// The check sits on a cover, whose size does not follow the density.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionMark

private val CheckMargin = 6.dp

/** J2K's check on a picked cover: the shared selection mark in the top end corner, clear of the badges and
 * the compact title. Both the mark and its room in the cover stay fixed while the cover follows the density. */
@Composable
internal fun BoxScope.LibrarySelectedCheck(modifier: Modifier = Modifier) {
    TachiSelectionMark(
        modifier = modifier.align(Alignment.TopEnd).padding(CheckMargin),
    )
}
