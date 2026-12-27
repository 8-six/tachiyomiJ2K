package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier

@Composable
@ReadOnlyComposable
fun tachiCardColor() = MaterialTheme.colorScheme.surfaceContainerHigh

@Composable
fun tachiItemColors(): ListItemColors = ListItemDefaults.colors(containerColor = tachiCardColor())

/** For rows that are not a list item. */
@Composable
@ReadOnlyComposable
fun Modifier.tachiCard(): Modifier = background(tachiCardColor())
