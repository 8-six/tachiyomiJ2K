// The check is drawn on a cover, whose size does not follow the density.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val CheckSize = 24.dp
private val CheckPadding = 4.dp
private val CheckMargin = 6.dp

/** J2K's check on a picked cover: a primary disc in the top end corner, clear of the badges and
 * the compact title. */
@Composable
internal fun BoxScope.LibrarySelectedCheck(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Default.Check,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimary,
        modifier =
            modifier
                .align(Alignment.TopEnd)
                .padding(CheckMargin)
                .size(CheckSize)
                .background(color = MaterialTheme.colorScheme.primary, shape = CircleShape)
                .padding(CheckPadding),
    )
}
