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


@Composable internal fun pt(n: String) = rememberVectorPainter(vec(n))
@Composable internal fun Act(n: String, m: Modifier = Modifier) = TachiIconButton(icon = vec(n), contentDescription = n, onClick = {}, modifier = m)
@Composable internal fun More() = TachiIconButton(icon = Icons.Filled.MoreVert, contentDescription = "m", onClick = {})
@Composable internal fun Search(hint: String, place: Modifier, typed: String = "", back: Boolean = false, filter: @Composable () -> Unit = { Act("filter_list") }) =
    TachiSearchBar(field = rememberTextFieldState(typed), hint = hint, clearLabel = "", onSearch = {}, modifier = place, hasBackArrow = back, actions = { filter() })
@Composable internal fun Btn(label: String, icon: String? = null, m: Modifier = Modifier.padding(end = 12.dp)) = Button(
    onClick = {}, colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    contentPadding = PaddingValues(horizontal = 16.dp), modifier = m.height(40.dp),
) { if (icon != null) { Icon(vec(icon), null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }; Text(label, style = MaterialTheme.typography.labelLarge) }
@Composable internal fun Src(name: String, note: String, first: Boolean = false, last: Boolean = false, bad: Boolean = false, off: Boolean = false, end: @Composable RowScope.() -> Unit = { More() }) =
    TachiCompactRow(title = name, summary = note, icon = { TachiSourceIcon(name = name, url = null, size = TachiSourceIconSize) }, modifier = Modifier.tachiCardRow(first, last), isProblem = bad, isOff = off, trailing = end)
@Composable internal fun Hint(n: String) = Icon(vec(n), null, Modifier.padding(horizontal = 12.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable internal fun Nav(at: Int, label: String = "Extensões", icon: String = "dns", m: Modifier = Modifier, count: Int = 2) = NavigationBar(m) {
    NavigationBarItem(at == 0, {}, { Icon(vec(if (at == 0) "library_filled" else "library_outline"), null) }, label = { Text("Biblioteca") })
    NavigationBarItem(at == 1, {}, { Icon(vec(if (at == 1) "recents_filled" else "recents_outline"), null) }, label = { Text("Recentes") })
    NavigationBarItem(at == 2, {}, { BadgedBox({ if (count > 0) Badge { Text("$count") } }) { Icon(vec(icon), null) } }, label = { Text(label) })
}

/** A cover as the library's compact grid draws it: the title on the cover, and its outline. */
@Composable internal fun Compact(i: Int, m: Modifier, label: String? = null, unread: Int? = null, picked: Boolean = false) = Box(m.padding(4.dp).aspectRatio(.68f)) {
    Box(Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium).border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)) {
        Art(i, Modifier.fillMaxSize())
        Text(works[i % 8].title, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 2,
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(.5f), Color.Black.copy(.85f)))).padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = 8.dp))
        if (label != null) TachiCoverLabel(label, Modifier.padding(6.dp))
        if (unread != null) Text("$unread", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 7.dp, vertical = 2.dp))
        if (picked) { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = .3f))); TachiSelectionMark(Modifier.align(Alignment.TopEnd).padding(4.dp)) }
    }
}
/** The comfortable one: the title under the cover. */
@Composable internal fun Titled(i: Int, m: Modifier, label: String? = null) = Column(m.padding(4.dp)) {
    Box(Modifier.fillMaxWidth().aspectRatio(.68f).clip(MaterialTheme.shapes.medium).border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)) { Art(i, Modifier.fillMaxSize()); if (label != null) TachiCoverLabel(label, Modifier.padding(6.dp)) }
    Text(works[i % 8].title, style = MaterialTheme.typography.bodySmall, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
}
@Composable internal fun Grid(cols: Int, rows: Int, item: @Composable (Int, Modifier) -> Unit) = repeat(rows) { r ->
    Row(Modifier.padding(horizontal = TachiTokens.CardMargin - 4.dp)) { repeat(cols) { c -> val i = r * cols + c; item(if (i > 7) i * 3 + 1 else i, Modifier.weight(1f)) } }
}
@Composable internal fun Shelf(name: String, note: String, from: Int) {
    TachiCompactRow(title = name, summary = note, icon = { TachiSourceIcon(name = name, url = null, size = TachiSourceIconSize) }, iconEdge = TachiTokens.CardMargin, trailing = { Icon(vec("down"), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp).rotate(-90f)) })
    LazyRow(contentPadding = PaddingValues(horizontal = TachiTokens.CardMargin - 4.dp)) { items((0..5).toList()) { Titled(from + it, Modifier.width(104.dp), if (it == 1) "Na biblioteca" else null) } }
}
/** A body that may run past the screen: what does not fit is cut. */
@Composable internal fun Cut(m: Modifier = Modifier, body: @Composable ColumnScope.() -> Unit) = Column(m.clipToBounds()) { Column(Modifier.wrapContentHeight(Alignment.Top, true), content = body) }
