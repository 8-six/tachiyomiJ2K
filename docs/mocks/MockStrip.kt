@file:Suppress("ALL")

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens




/** The approved first step, free of downloads: what leads it, its text, a note, one action and its bar. */
@Composable internal fun Strip(
    text: String, note: String = "", second: String? = null, bad: Boolean = false, off: Boolean = false, handle: Boolean = true,
    progress: Float? = null, busy: Boolean = false, lead: (@Composable () -> Unit)? = null, action: @Composable () -> Unit = {},
) = Column {
    if (handle) Handle() else Spacer(Modifier.height(4.dp))
    Row(Modifier.padding(start = TachiTokens.ListHorizontalMargin, end = 4.dp).height(if (second == null) 48.dp else 56.dp), verticalAlignment = Alignment.CenterVertically) {
        if (lead != null) { lead(); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (second != null) Text(second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action()
    }
    when {
        busy -> Box(Modifier.fillMaxWidth().height(4.dp).background(ProgressIndicatorDefaults.linearTrackColor)) { Box(Modifier.padding(start = 90.dp).width(130.dp).fillMaxHeight().clip(CircleShape).background(ProgressIndicatorDefaults.linearColor)) }
        progress != null -> LinearProgressIndicator({ progress }, Modifier.fillMaxWidth(), color = if (bad) MaterialTheme.colorScheme.error else ProgressIndicatorDefaults.linearColor, drawStopIndicator = {})
        else -> Spacer(Modifier.height(4.dp))
    }
}
@Composable internal fun Mini(i: Int, m: Modifier = Modifier.size(30.dp, 42.dp)) = Art(i, m.clip(MaterialTheme.shapes.small).border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small))
@Composable internal fun Pile(vararg i: Int) = Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) { i.forEach { Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small).padding(start = 2.dp)) { Mini(it) } } }
@Composable internal fun Done() = Icon(Icons.Filled.CheckCircle, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
@Composable internal fun Word(t: String) = TachiTextButton(onClick = {}) { Text(t) }
@Composable internal fun Go() = Box(Modifier.size(48.dp), Alignment.Center) { Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), Alignment.Center) { Icon(Icons.Filled.PlayArrow, null, Modifier.size(20.dp)) } }
