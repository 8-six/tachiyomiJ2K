package eu.kanade.tachiyomi.feature.downloads.components

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

/** [bytes] in the device's locale and units, such as "1.2 GB". */
@Composable
@ReadOnlyComposable
internal fun storageSize(bytes: Long): String = Formatter.formatShortFileSize(LocalContext.current, bytes)
