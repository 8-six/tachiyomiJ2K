package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** A button of the settings sheet drawn as tall as its chips. It still takes touches over 48 dp. */
internal fun Modifier.compactButton(): Modifier = heightIn(min = FilterChipDefaults.Height)

/** The button's own padding without the vertical part, which would make it taller than a chip. */
internal val CompactButtonPadding =
    PaddingValues(horizontal = ButtonDefaults.ContentPadding.calculateLeftPadding(LayoutDirection.Ltr), vertical = 0.dp)
