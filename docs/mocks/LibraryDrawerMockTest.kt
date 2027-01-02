@file:Suppress("ALL")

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
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign


@OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class, ExperimentalLayoutApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w411dp-h891dp-night-360dpi", fontScale = 0.9f)
class LibraryDrawerMockTest {
    @get:Rule val rule = createComposeRule()
    private fun shot(name: String, dark: Boolean = true, content: @Composable () -> Unit) {
        rule.setContent { TachiTheme(darkTheme = dark, dynamicColor = false) { Surface(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) { content() } } } }
        rule.waitForIdle()
        captureScreenRoboImage(mockFile(name))
    }
    private val base = Look()
    private val small = Look(cols = 4)
    private val comfy = Look(Fmt.COMFY, 2)
    private val rich = Look(cols = 3, author = true, down = true, source = true)
    private val l = Look(cols = 3); private val four = Look(cols = 4, down = true); private val lst = Look(Fmt.LIST)
    private val kinds = listOf<Pair<String, @Composable (Look) -> Unit>>()
    @Test fun t1() = shot("t1") { Home(l) { Top(l); Named(l) } }
    @Test fun t1b() = shot("t1b") { Home(four) { Top(four); Named(four) } }
    @Test @Config(qualifiers = "+notnight") fun t1l() = shot("t1l", false) { Home(l) { Top(l); Named(l) } }
    @Test fun t2() = shot("t2") { Home(l) { Top(l); AllTap(l) } }
    @Test fun t2b() = shot("t2b") { Home(dots) { Top(dots); AllTap(dots) } }
    @Test @Config(qualifiers = "+notnight") fun t2l() = shot("t2l", false) { Home(l) { Top(l); AllTap(l) } }
    @Test fun t3() = shot("t3") { Home(l) { Top(l); Grow(l) } }
    @Test fun t3b() = shot("t3b") { Home(four) { Top(four); Grow(four) } }
    @Test @Config(qualifiers = "+notnight") fun t3l() = shot("t3l", false) { Home(l) { Top(l); Grow(l) } }
    private val dots = Look(cols = 4, down = true, unread = 1)
    private fun round(k: Int, n: Int) = RoundedCornerShape(if (k == 0) 20.dp else 4.dp, if (k == n - 1) 20.dp else 4.dp, if (k == n - 1) 20.dp else 4.dp, if (k == 0) 20.dp else 4.dp)

    // 1: icon and name inside the button, three to a row
    @Composable private fun Named(l: Look) = Column(Modifier.padding(top = 8.dp)) {
        val m = marks(l); val rows = m.chunked(3)
        Column(Modifier.padding(horizontal = edge), verticalArrangement = Arrangement.spacedBy(2.dp)) { rows.forEachIndexed { r, p -> Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { p.forEachIndexed { k, (t, on, i) ->
            val big = 20.dp; val s = 4.dp; val top = r == 0; val end = r == rows.lastIndex
            Row(Modifier.weight(1f).height(42.dp).clip(if (on) CircleShape else RoundedCornerShape(if (top && k == 0) big else s, if (top && k == 2) big else s, if (end && k == 2) big else s, if (end && k == 0) big else s)).background(if (on) C.primary else C.surfaceContainerHighest), Arrangement.Center, Alignment.CenterVertically) {
                Icon(vec(i), null, Modifier.size(18.dp), tint = if (on) C.onPrimary else C.onSurfaceVariant); Text(t, style = S.labelLarge, color = if (on) C.onPrimary else C.onSurface, modifier = Modifier.padding(start = 8.dp), maxLines = 1) } } } } }
        Spacer(Modifier.height(6.dp)); Choices(l)
    }
    // 2: everything is one tap, the two choices too
    @Composable private fun AllTap(l: Look) = Column(Modifier.padding(top = 8.dp)) {
        Row6(l); Spacer(Modifier.height(14.dp))
        Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Trio("Não lidos", l.unread, Modifier.weight(1f)) { k, c -> when (k) { 0 -> Icon(vec("close"), null, Modifier.size(18.dp), tint = c); 1 -> Box(Modifier.size(9.dp).clip(CircleShape).background(c)); else -> Text("12", style = S.labelLarge, color = c) } }
            Trio("Capas", 0, Modifier.weight(1f)) { k, c -> Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = if (k == 2) Alignment.Top else Alignment.Bottom) { listOf(listOf(16, 16, 16), listOf(12, 18, 9), listOf(18, 11, 18))[k].forEach { h -> Box(Modifier.size(7.dp, h.dp).clip(RoundedCornerShape(2.dp)).background(c)) } } }
        }
    }
    @Composable private fun Trio(t: String, at: Int, m: Modifier, draw: @Composable (Int, Color) -> Unit) = Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { repeat(3) { k -> val on = k == at; Box(Modifier.weight(1f).height(40.dp).clip(if (on) CircleShape else round(k, 3)).background(if (on) C.primary else C.surfaceContainerHighest), Alignment.Center) { draw(k, if (on) C.onPrimary else C.onSurfaceVariant) } } }
        Text(t, style = S.labelMedium, modifier = Modifier.padding(top = 4.dp))
    }
    @Composable private fun Row6(l: Look) = Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(2.dp)) { val m = marks(l); m.forEachIndexed { k, (t, on, i) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(40.dp).clip(if (on) CircleShape else round(k, m.size)).background(if (on) C.primary else C.surfaceContainerHighest), Alignment.Center) { Icon(vec(i), null, Modifier.size(20.dp), tint = if (on) C.onPrimary else C.onSurfaceVariant) }
        Text(t, style = S.labelMedium, color = C.onSurface, modifier = Modifier.padding(top = 4.dp), maxLines = 1) } } }
    // 3: the ones that are on open up and say their name
    @Composable private fun Grow(l: Look) = Column(Modifier.padding(top = 8.dp)) { val m = marks(l)
        Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(3.dp)) { m.forEachIndexed { k, (t, on, i) ->
            Row(Modifier.weight(if (on) 2.5f else 1f).height(44.dp).clip(if (on) CircleShape else round(k, m.size)).background(if (on) C.primary else C.surfaceContainerHighest), Arrangement.Center, Alignment.CenterVertically) { Icon(vec(i), null, Modifier.size(18.dp), tint = if (on) C.onPrimary else C.onSurfaceVariant); if (on) Text(t, style = S.labelMedium, color = C.onPrimary, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 5.dp)) } } }
        Spacer(Modifier.height(6.dp)); Choices(l)
    }

    /** The app's own miniatures, as LibraryPreviews draws them. */
    @Composable private fun Bar(m: Modifier) = Box(m.height(4.dp).background(C.onSurface.copy(.6f), CircleShape))
    @Composable private fun Cov(m: Modifier) = Box(m.background(C.onSurfaceVariant.copy(.35f), RoundedCornerShape(4.dp)))
    @Composable private fun Draft(f: Fmt) = Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (f) {
            Fmt.ROW -> repeat(2) { Bar(Modifier.width(24.dp)); Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(3) { Cov(Modifier.weight(1f).fillMaxHeight()) } } }
            Fmt.LIST -> repeat(4) { Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Cov(Modifier.width(10.dp).fillMaxHeight()); Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) { Bar(Modifier.fillMaxWidth()); Bar(Modifier.fillMaxWidth(.6f)) } } }
            else -> repeat(2) { Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(2) {
                if (f == Fmt.COMFY) Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) { Cov(Modifier.weight(1f).fillMaxWidth()); Bar(Modifier.fillMaxWidth()) }
                else Box(Modifier.weight(1f).fillMaxHeight()) { Cov(Modifier.fillMaxSize()); Bar(Modifier.align(Alignment.BottomCenter).padding(3.dp).fillMaxWidth()) } } } }
        }
    }
    @Composable private fun Top(l: Look) = Column {
        Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Fmt.entries.forEach { f -> val on = f == l.fmt
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().aspectRatio(.95f).clip(RoundedCornerShape(16.dp)).background(C.surfaceContainerHighest).border(if (on) 3.dp else 1.dp, if (on) C.primary else C.outlineVariant, RoundedCornerShape(16.dp)).padding(10.dp)) { Draft(f) }
                Text(f.label, style = S.labelMedium, color = if (on) C.primary else C.onSurface, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
            } } }
        Size(l)
    }
    @Composable private fun Check(t: String, on: Boolean, m: Modifier) = Row(m.height(38.dp), verticalAlignment = Alignment.CenterVertically) { Icon(vec(if (on) "check_box" else "check_box_blank"), null, Modifier.size(22.dp), tint = if (on) C.primary else C.onSurfaceVariant); Text(t, style = S.bodyMedium, modifier = Modifier.padding(start = 12.dp)) }
    private val reads = listOf("Oculto", "Ponto", "Número")
    /** A choice as the app's rows show it: its name, what it is now, and the arrow that opens the menu. */
    @Composable private fun Now(t: String, v: String, m: Modifier = Modifier.fillMaxWidth().padding(horizontal = edge)) = Row(m.height(44.dp), verticalAlignment = Alignment.CenterVertically) { Text(t, style = S.bodyMedium, modifier = Modifier.weight(1f)); Text(v, style = S.bodyMedium, color = C.primary, maxLines = 1); Icon(vec("down"), null, Modifier.padding(start = 4.dp).size(20.dp), tint = C.onSurfaceVariant) }
    @Composable private fun Choices(l: Look) = Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(24.dp)) { Now("Não lidos", reads[l.unread], Modifier.weight(1f)); if (l.fmt != Fmt.LIST) Now("Capas", "Iguais", Modifier.weight(1f)) else Spacer(Modifier.weight(1f)) }
    private fun marks(l: Look) = (if (l.fmt == Fmt.LIST) listOf() else listOf(Triple("Título", l.title, "sort_by_alpha"), Triple("Autor", l.author, "author"))) + listOf(Triple("Contorno", l.outline, "crop_free"), Triple("Baixados", l.down, "download"), Triple("Fonte", l.source, "source"), Triple("Idioma", l.lang, "translate"))
    @Composable private fun Checks(l: Look) = Column(Modifier.padding(top = if (l.fmt == Fmt.LIST) 10.dp else 4.dp)) {
        marks(l).chunked(2).forEach { p -> Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(24.dp)) { p.forEach { Check(it.first, it.second, Modifier.weight(1f)) } } }; Choices(l)
    }
    @Composable private fun Icons6(l: Look) = Column(Modifier.padding(top = 8.dp)) {
        val m = marks(l)
        Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(2.dp)) { m.forEachIndexed { k, (t, on, i) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(40.dp).clip(if (on) CircleShape else RoundedCornerShape(if (k == 0) 20.dp else 4.dp, if (k == m.lastIndex) 20.dp else 4.dp, if (k == m.lastIndex) 20.dp else 4.dp, if (k == 0) 20.dp else 4.dp)).background(if (on) C.primary else C.surfaceContainerHighest), Alignment.Center) { Icon(vec(i), null, Modifier.size(20.dp), tint = if (on) C.onPrimary else C.onSurfaceVariant) }
            Text(t, style = S.labelMedium, color = C.onSurface, modifier = Modifier.padding(top = 4.dp), maxLines = 1) } } }
        Spacer(Modifier.height(6.dp)); Choices(l)
    }
    @Composable private fun Values(l: Look) = Column(Modifier.padding(top = 2.dp)) { Now("Na capa", marks(l).filter { it.second && it.first != "Contorno" }.joinToString { it.first }.lowercase().replaceFirstChar { it.uppercase() } + " e não lidos"); Now("Capas", "Iguais") }
    @Composable private fun Pop(l: Look) = Surface(Modifier.padding(start = 176.dp, top = 372.dp).width(212.dp), shape = RoundedCornerShape(16.dp), color = C.surfaceContainerHighest, shadowElevation = 8.dp) { Column(Modifier.padding(vertical = 8.dp)) {
        marks(l).forEach { Check(it.first, it.second, Modifier.padding(horizontal = 14.dp)) }; TachiDivider(Modifier.padding(vertical = 4.dp)); Now("Não lidos", reads[l.unread], Modifier.padding(horizontal = 14.dp)) } }

    private val C @Composable get() = MaterialTheme.colorScheme
    private val S @Composable get() = MaterialTheme.typography
    private val M @Composable get() = TachiTokens.CardMargin
    private val edge @Composable get() = TachiTokens.ListHorizontalMargin
    private val news = listOf(3, 0, 12, 1, 0, 2, 5, 1)
    private val authors = listOf("I. Prado", "T. Moraes", "L. Sato", "B. Quintela", "N. Reis", "O. Campos", "M. Abelha", "V. Pires")

    // ---- the library itself, drawn as the drawer says; the same code draws the miniatures ----
    @Composable private fun Pic(i: Int, l: Look, m: Modifier, name: Boolean = false, badges: Boolean = true) {
        val k = i % 8
        Box(m.clip(MaterialTheme.shapes.medium).then(if (l.outline) Modifier.border(1.dp, C.outlineVariant, MaterialTheme.shapes.medium) else Modifier)) {
            Art(k, Modifier.fillMaxSize())
            if (name && l.title) Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(.5f), Color.Black.copy(.85f)))).padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = 8.dp)) {
                Text(works[k].title, style = S.labelMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (l.author) Text(authors[k], style = S.labelSmall, color = Color.White.copy(.75f), maxLines = 1)
            }
            if (badges) Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (news[k] > 0 && l.unread == 2) Tag { Text("${news[k]}", style = S.labelSmall, color = C.onPrimary) }
                if (news[k] > 0 && l.unread == 1) Box(Modifier.size(10.dp).clip(CircleShape).background(C.primary))
                if (l.down && k % 3 != 1) Tag(C.tertiary) { Icon(vec("download"), null, Modifier.size(12.dp), tint = C.onTertiary) }
                if (l.lang) Tag(C.surfaceContainerHighest) { Text("PT", style = S.labelSmall, color = C.onSurface) }
            }
            if (l.source) Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) { TachiSourceIcon(name = listOf("Maré", "Varanda", "Farol")[k % 3], url = null, size = 22.dp) }
        }
    }
    @Composable private fun Tag(color: Color = C.primary, body: @Composable () -> Unit) = Box(Modifier.height(20.dp).widthIn(min = 20.dp).clip(CircleShape).background(color).padding(horizontal = 5.dp), Alignment.Center) { body() }
    @Composable private fun Lib(l: Look, from: Int = 0, heads: Boolean = true) = Column(Modifier.wrapContentHeight(Alignment.Top, true)) {
        when (l.fmt) {
            Fmt.ROW -> listOf("Lendo" to 24, "Para ler" to 11, "Pausadas" to 7, "Concluídas" to 30).forEachIndexed { r, (t, n) ->
                TachiFoldTitle(title = t, count = n, isExpanded = true, onExpandedChange = {}) { Act("sort") }
                LazyRow(contentPadding = PaddingValues(horizontal = M - 4.dp)) { items(6) { c -> Column(Modifier.width(112.dp).padding(4.dp)) { Pic(from + r * 3 + c, l, Modifier.fillMaxWidth().aspectRatio(.68f)); Text(works[(from + r * 3 + c) % 8].title, style = S.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)) } } }
            }
            else -> {
                if (heads) TachiFoldTitle(title = "Lendo", count = 24, isExpanded = true, onExpandedChange = {}) { Act("sort") }
                if (l.fmt == Fmt.LIST) repeat(13) { i -> val k = (from + i) % 8
                    Row(Modifier.fillMaxWidth().padding(start = edge, end = 16.dp).height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                        Pic(k, l, Modifier.size(38.dp, 54.dp), badges = false)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(works[k].title, style = S.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(authors[k], style = S.bodySmall, color = C.onSurfaceVariant) }
                        if (news[k] > 0) Tag { Text("${news[k]}", style = S.labelSmall, color = C.onPrimary) }
                    }
                } else repeat(7) { r -> Row(Modifier.padding(horizontal = M - 4.dp)) { repeat(l.cols) { c -> val i = from + r * (if (l.cols == 4) 5 else l.cols) + c
                    if (l.fmt == Fmt.COMFY) Column(Modifier.weight(1f).padding(4.dp)) { Pic(i, l, Modifier.fillMaxWidth().aspectRatio(.68f)); Text(works[i % 8].title, style = S.bodySmall, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)) }
                    else Pic(i, l, Modifier.weight(1f).padding(4.dp).aspectRatio(.68f), name = true)
                } } }
            }
        }
    }
    /** The real library, small: [scale] of its size. */
    @Composable private fun Small(l: Look, scale: Float, m: Modifier, heads: Boolean = true) {
        val d = LocalDensity.current
        Box(m.clipToBounds().background(C.surface)) { CompositionLocalProvider(LocalDensity provides Density(d.density * scale, d.fontScale)) { Column(Modifier.padding(top = if (l.fmt == Fmt.LIST || !heads) 12.dp else 4.dp)) { Lib(l, heads = heads) } } }
    }

    @Composable private fun Home(l: Look, dim: Boolean = false, first: @Composable () -> Unit = { Handle(); Spacer(Modifier.height(10.dp)) }, body: (@Composable () -> Unit)? = null) = Box(Modifier.fillMaxSize()) {
        Column(Modifier.clipToBounds()) {
            TachiTabHeader(title = "Biblioteca", scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(), actions = { More() }) { Search("Pesquisar título, tags, fonte", it) }
            Box(Modifier.clipToBounds()) { Lib(l) }
        }
        if (dim) Box(Modifier.fillMaxSize().background(Color.Black.copy(.32f)))
        Column(Modifier.align(Alignment.BottomCenter)) { Drawer(1f, first, if (body == null) null else { { Column(Modifier.padding(bottom = 8.dp)) { body() } } }); Nav(0) }
    }

    // ---- pieces ----
    @Composable private fun Frame(on: Boolean, m: Modifier, body: @Composable BoxScope.() -> Unit) = Box(m.clip(MaterialTheme.shapes.large).border(if (on) 3.dp else 1.dp, if (on) C.primary else C.outlineVariant, MaterialTheme.shapes.large), content = body)
    @Composable private fun Formats(l: Look, h: Dp = 112.dp) = Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Fmt.entries.forEach { f -> val on = f == l.fmt
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Frame(on, Modifier.fillMaxWidth().height(h)) { Small(l.copy(fmt = f), .27f, Modifier.fillMaxSize(), heads = false) }
                Text(f.label, style = S.labelMedium, color = if (on) C.primary else C.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
            }
        }
    }
    @Composable private fun Size(l: Look, end: Dp = edge) {
        val on = l.fmt == Fmt.COMFY || l.fmt == Fmt.COMPACT
        if (!on) return
        Row(Modifier.fillMaxWidth().padding(start = edge, end = end, top = 10.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${l.cols} por linha", style = S.bodyMedium, modifier = Modifier.width(92.dp))
            TachiSlider(state = remember(l.cols) { SliderState(value = l.cols.toFloat(), steps = 4, trackRange = 1f..6f) }, onValueChange = {}, modifier = Modifier.weight(1f))
        }
    }
    @Composable private fun Flip(t: String, on: Boolean) = Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(t, style = S.bodyMedium, modifier = Modifier.weight(1f)); Box(Modifier.width(44.dp), Alignment.CenterEnd) { TachiSwitch(on) }
    }
    @Composable private fun TachiSwitch(on: Boolean) = Switch(on, {}, Modifier.graphicsLayer(scaleX = .8f, scaleY = .8f), thumbContent = if (on) ({ Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }) else null)
    /** One cover, large, that changes with each switch beside it. */
    @Composable private fun Cover(l: Look) = Column {
        TachiDivider(Modifier.padding(top = 8.dp, bottom = 12.dp))
        Row(Modifier.padding(start = edge, end = edge), verticalAlignment = Alignment.CenterVertically) {
            Pic(2, l, Modifier.width(148.dp).aspectRatio(.68f), name = true)
            Column(Modifier.weight(1f).padding(start = 20.dp)) { Flip("Título", l.title); Flip("Autor", l.author); Flip("Contorno", l.outline); Flip("Baixados", l.down); Flip("Fonte", l.source); Flip("Idioma", l.lang) }
        }
        Spacer(Modifier.height(10.dp))
        Pick("Não lidos", listOf("Oculto", "Ponto", "Número"), l.unread); Pick("Capas", listOf("Iguais", "Original", "Intercalada"), 0)
    }
    @Composable private fun Pick(t: String, o: List<String>, on: Int) = Row(Modifier.fillMaxWidth().padding(horizontal = edge, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(t, style = S.bodyMedium, modifier = Modifier.width(84.dp))
        Row(Modifier.weight(1f).height(40.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) { o.forEachIndexed { k, n ->
            Box(Modifier.weight(1f).fillMaxHeight().clip(if (k == on) CircleShape else RoundedCornerShape(if (k == 0) 20.dp else 4.dp, if (k == o.lastIndex) 20.dp else 4.dp, if (k == o.lastIndex) 20.dp else 4.dp, if (k == 0) 20.dp else 4.dp)).background(if (k == on) C.primary else C.surfaceContainerHighest), Alignment.Center) { Text(n, style = S.labelLarge, color = if (k == on) C.onPrimary else C.onSurface, maxLines = 1) }
        } }
    }

    // B1: the library stays in sight and changes at once; pulling further asks about the cover.
    @Composable private fun Live(l: Look, more: Boolean = false) = Column { Formats(l); Size(l); if (more) Cover(l) }

    // B2: a page for each format, one large preview at a time.
    @Composable private fun Pages(l: Look) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val at = l.fmt.ordinal
        Box(Modifier.fillMaxWidth().height(372.dp).clipToBounds()) {
            listOf(-1, 1, 0).forEach { k -> Fmt.entries.getOrNull(at + k)?.let { f ->
                Frame(k == 0, Modifier.align(Alignment.Center).offset(x = (k * 226).dp).size(if (k == 0) 212.dp else 190.dp, if (k == 0) 364.dp else 326.dp).alpha(if (k == 0) 1f else .6f)) { Small(l.copy(fmt = f), if (k == 0) .52f else .46f, Modifier.fillMaxSize()) }
            } }
        }
        Text(l.fmt.label, style = S.titleMedium, modifier = Modifier.padding(top = 12.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(4) { Box(Modifier.size(if (it == at) 18.dp else 6.dp, 6.dp).clip(CircleShape).background(if (it == at) C.primary else C.outlineVariant)) } }
        Row(Modifier.padding(top = 10.dp).fillMaxWidth().padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (l.fmt == Fmt.COMFY || l.fmt == Fmt.COMPACT) Row(Modifier.weight(1f).height(48.dp).clip(CircleShape).background(C.surfaceContainerHighest), verticalAlignment = Alignment.CenterVertically) { Sign("−"); Text("${l.cols} por linha", style = S.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)); Sign("+") }
            Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).background(C.surfaceContainerHighest), Alignment.Center) { Text("O que aparece na capa", style = S.labelLarge) }
        }
    }
    @Composable private fun Sign(t: String) = Box(Modifier.size(48.dp), Alignment.Center) { Text(t, style = S.titleLarge) }

    // B3: the formats are the first step, always at hand.
    @Composable private fun Tools(l: Look) = Column {
        Handle()
        Row(Modifier.fillMaxWidth().padding(horizontal = edge, vertical = 6.dp).height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) { Fmt.entries.forEachIndexed { k, f -> val on = f == l.fmt
                Box(Modifier.weight(1f).height(40.dp).clip(if (on) CircleShape else RoundedCornerShape(if (k == 0) 20.dp else 4.dp, if (k == 3) 20.dp else 4.dp, if (k == 3) 20.dp else 4.dp, if (k == 0) 20.dp else 4.dp)).background(if (on) C.primary else C.surfaceContainerHighest), Alignment.Center) { Icon(vec(f.icon), null, Modifier.size(20.dp), tint = if (on) C.onPrimary else C.onSurface) }
            } }
            Spacer(Modifier.width(12.dp)); Sign("−"); Text("${l.cols}", style = S.titleMedium); Sign("+")
        }
    }

    // B4: each category with its own miniature.
    @Composable private fun PerShelf(open: Int?) = Column {
        Row(Modifier.fillMaxWidth().padding(start = edge, end = edge).height(52.dp), verticalAlignment = Alignment.CenterVertically) { Text("Todas iguais", style = S.bodyLarge, modifier = Modifier.weight(1f)); TachiSwitch(open == null) }
        if (open == null) { Formats(base); Size(base); return@Column }
        listOf(Triple("Lendo", 24, if (open == 1) Fmt.COMFY else Fmt.COMPACT), Triple("Para ler", 11, Fmt.ROW), Triple("Pausadas", 7, Fmt.LIST), Triple("Concluídas", 30, Fmt.COMPACT)).forEachIndexed { k, (t, n, f) ->
            val on = k == open
            Column(Modifier.padding(horizontal = M, vertical = 1.dp).clip(RoundedCornerShape(if (k == 0) 20.dp else 4.dp, if (k == 0) 20.dp else 4.dp, if (k == 3) 20.dp else 4.dp, if (k == 3) 20.dp else 4.dp)).background(C.surfaceContainerHighest).padding(bottom = if (on) 12.dp else 0.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp).height(68.dp), verticalAlignment = Alignment.CenterVertically) {
                    Small(Look(f), .13f, Modifier.size(42.dp, 54.dp).clip(MaterialTheme.shapes.small), heads = false)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(t, style = S.titleMedium); Text("${f.label} • $n obras", style = S.bodySmall, color = C.onSurfaceVariant) }
                    Icon(vec(if (on) "up" else "down"), null, Modifier.padding(horizontal = 12.dp), tint = if (on) C.primary else C.onSurfaceVariant)
                }
                if (on) Formats(Look(f), 96.dp)
            }
        }
        Size(base)
    }
}
