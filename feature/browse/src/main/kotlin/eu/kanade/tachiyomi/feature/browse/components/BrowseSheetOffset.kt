package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState

/** Where the top of the sheet stands, or null before its first layout: a restored open sheet is drawn before it. */
@OptIn(ExperimentalMaterial3Api::class)
internal fun SheetState.offsetOrNull(): Float? = runCatching { requireOffset() }.getOrNull()
