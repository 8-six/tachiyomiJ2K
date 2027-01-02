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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

@OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class, ExperimentalLayoutApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w411dp-h891dp-night-360dpi", fontScale = 0.9f)
class ExtensionsMockTest {
    @get:Rule val rule = createComposeRule()
    private fun shot(name: String, dark: Boolean = true, content: @Composable () -> Unit) {
        rule.setContent { TachiTheme(darkTheme = dark, dynamicColor = false) { Surface(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) { content() } } } }
        rule.waitForIdle(); captureScreenRoboImage(mockFile(name))
    }
    private val more: @Composable () -> Unit = { Strip("Instalar extensões") { Icon(vec("up"), null, Modifier.padding(12.dp), tint = C.onSurfaceVariant) } }
    private val moreOpen: @Composable () -> Unit = { Strip("Instalar extensões") { Icon(vec("down"), null, Modifier.padding(12.dp), tint = C.onSurfaceVariant) } }
    private val fresh: @Composable () -> Unit = { Strip("Ilha Scans e Novelário têm versão nova") { Word("Atualizar") } }

    @Test fun c1() = shot("c1") { Page(more) { One() } }
    @Test fun c1o() = shot("c1o") { Page(moreOpen, 564.dp, { One() }) { OneCat() } }
    @Test @Config(qualifiers = "+notnight") fun c1l() = shot("c1l", false) { Page(fresh) { One() } }
    @Test fun c2() = shot("c2") { Page(more) { Loose() } }
    @Test fun c2o() = shot("c2o") { Page(moreOpen, 564.dp, { Loose() }) { LooseCat() } }
    @Test @Config(qualifiers = "+notnight") fun c2l() = shot("c2l", false) { Page(fresh) { Loose() } }
    @Test fun c3() = shot("c3") { Page(more) { Pairs() } }
    @Test fun c3o() = shot("c3o") { Page(moreOpen, 564.dp, { Pairs() }) { PairsCat() } }
    @Test @Config(qualifiers = "+notnight") fun c3l() = shot("c3l", false) { Page(fresh) { Pairs() } }
    @Test fun c4() = shot("c4") { Page(more) { Hist() } }
    @Test fun c4o() = shot("c4o") { Page(moreOpen, 564.dp, { Hist() }) { HistCat() } }
    @Test @Config(qualifiers = "+notnight") fun c4l() = shot("c4l", false) { Page(fresh) { Hist() } }
    @Test fun d1() = shot("d1") { Page(more, -1.dp, { One() }) { Detail(true) } }
    @Test fun d2() = shot("d2") { Page(more, -1.dp, { One() }) { Detail(false) } }
    @Test @Config(qualifiers = "+notnight") fun d3() = shot("d3", false) { Page(more, -1.dp, { One() }) { Detail(true) } }

    @Test fun c1r() = shot("c1r") { Page(more) { Up(216.dp) { One() } } }
    @Test fun c2r() = shot("c2r") { Page(more) { Up(250.dp) { Loose() } } }
    @Test fun c3r() = shot("c3r") { Page(more) { Up(120.dp) { Pairs() } } }
    @Test fun c4r() = shot("c4r") { Page(more) { Up(262.dp) { Hist() } } }
    @Composable private fun Up(y: Dp, b: @Composable () -> Unit) = Box(Modifier.offset(y = -y)) { Column { b() } }
    @Composable private fun Flat(t: String, add: Boolean = false) = Row(Modifier.fillMaxWidth().padding(start = M, end = M + 4.dp, top = 8.dp).height(40.dp), verticalAlignment = Alignment.CenterVertically) { Text(t, style = Y.titleSmall, modifier = Modifier.weight(1f)); if (add) Word("Adicionar") }

    private val C @Composable get() = MaterialTheme.colorScheme
    private val Y @Composable get() = MaterialTheme.typography
    private val M @Composable get() = TachiTokens.CardMargin
    private val edge @Composable get() = TachiTokens.ListHorizontalMargin

    /** Invented icons, each drawn its own way, as those of real extensions are. */
    @Composable private fun Logo(n: String, size: Dp = 32.dp, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(size * .24f)) {
        @Composable fun letters(t: String, bg: Color, fg: Color, f: FontFamily = FontFamily.Default, k: Float = .42f) = Box(Modifier.size(size).clip(shape).background(bg), Alignment.Center) { Text(t, color = fg, fontSize = (size.value * k).sp, fontFamily = f, fontWeight = FontWeight.Bold, maxLines = 1, letterSpacing = 0.sp) }
        @Composable fun draw(bg: Color, d: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) = Canvas(Modifier.size(size).clip(shape)) { drawRect(bg); d() }
        when (n) {
            "Ilha Scans" -> Art(0, Modifier.size(size).clip(shape))
            "Novelário" -> letters("Nv", Color(0xFFF6EFE2), Color(0xFF5B2B1C), FontFamily.Serif, .5f)
            "Biblioteca Popular do Bairro Alto" -> draw(Color(0xFF2E5E4E)) { val w = this.size.width; listOf(.2f to .55f, .38f to .7f, .56f to .6f, .72f to .48f).forEachIndexed { i, (x, h) -> drawRect(listOf(Color(0xFFF2C14E), Color(0xFFF7F3E9), Color(0xFFE76F51), Color(0xFFF7F3E9))[i], Offset(w * x, w * (.82f - h)), Size(w * .13f, w * h)) } }
            "Mu" -> letters("無", Color.Black, Color.White, k = .56f)
            "Estação Norte" -> draw(Color(0xFFF5F5F5)) { val w = this.size.width; drawCircle(Color(0xFF1F3C88), w * .36f, Offset(w / 2, w / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(w * .09f)); drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(w * .5f, w * .2f); lineTo(w * .62f, w * .5f); lineTo(w * .5f, w * .8f); lineTo(w * .38f, w * .5f); close() }, Color(0xFFD7263D)) }
            "Harbor Reads" -> Art(2, Modifier.size(size).clip(shape))
            "Estúdio Maré" -> draw(Color(0xFF0E7C86)) { val w = this.size.width; listOf(.35f, .55f, .75f).forEach { y -> drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(0f, w * y); cubicTo(w * .25f, w * (y - .16f), w * .35f, w * (y + .14f), w * .55f, w * y); cubicTo(w * .75f, w * (y - .14f), w * .85f, w * (y + .1f), w, w * y) }, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(w * .07f)) } }
            "Porto Scans" -> letters("P", Color(0xFF8A8F98), Color.White)
            "Pastas locais" -> Box(Modifier.size(size).clip(shape).background(C.secondaryContainer), Alignment.Center) { Icon(Icons.Filled.Home, null, Modifier.size(size * .58f), tint = C.onSecondaryContainer) }
            "Farol Comics" -> Art(3, Modifier.size(size).clip(shape)); "Maresia" -> Art(7, Modifier.size(size).clip(shape)); "Recife" -> letters("rc", Color(0xFFE4572E), Color(0xFFFFF4E6), FontFamily.Monospace)
            "Tinta Fresca" -> draw(Color(0xFFFFD23F)) { val w = this.size.width; drawCircle(Color(0xFF111111), w * .22f, Offset(w * .5f, w * .6f)); drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(w * .5f, w * .16f); lineTo(w * .31f, w * .5f); lineTo(w * .69f, w * .5f); close() }, Color(0xFF111111)) }
            "Ventania" -> Art(5, Modifier.size(size).clip(shape)); "Ancoradouro" -> letters("A", Color(0xFF10316B), Color(0xFFFFC145), FontFamily.Serif, .6f)
            "Quadrinhos do Sertão" -> Art(6, Modifier.size(size).clip(shape)); "Meia-noite" -> Art(4, Modifier.size(size).clip(shape)); "Bússola" -> letters("N", Color.White, Color(0xFFCC2936), k = .6f)
            else -> letters(n.take(1), Color(0xFF555B66), Color.White)
        }
    }

    @Composable private fun Page(first: @Composable () -> Unit, open: Dp? = null, back: (@Composable () -> Unit)? = null, body: @Composable () -> Unit) = Box(Modifier.fillMaxSize()) {
        Column(Modifier.clipToBounds()) {
            TachiTabHeader(title = "Extensões", scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(), actions = { More() }) { Search("Pesquisar extensões", it) }
            Spacer(Modifier.height(4.dp)); Cut { (back ?: body)() }
        }
        if (open != null && open < 0.dp) Box(Modifier.fillMaxSize().background(Color.Black.copy(.32f)))
        Column(Modifier.align(Alignment.BottomCenter)) {
            Drawer(1f, if (open != null && open < 0.dp) ({ Handle(); Spacer(Modifier.height(10.dp)) }) else first, if (open == null) null else { { Column(if (open > 0.dp) Modifier.height(open - 46.dp).clipToBounds() else Modifier.padding(bottom = 8.dp)) { Column(Modifier.wrapContentHeight(Alignment.Top, open > 0.dp)) { body() } } } })
            Nav(2, count = 2)
        }
    }
    @Composable private fun Title(t: String, add: Boolean = false) = TachiSectionTitle(title = t, action = { if (add) TachiTextButton(onClick = {}, modifier = Modifier.padding(end = 4.dp)) { Text("Adicionar") } })
    @Composable private fun Side(t: String, bad: Boolean = false) = Text(t, style = Y.bodySmall, color = if (bad) C.error else C.onSurfaceVariant)
    @Composable private fun Adult() = Text("+18", style = Y.labelSmall, color = C.error, modifier = Modifier.border(1.dp, C.error.copy(.5f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 1.dp))

    // 1. One line for each
    @Composable private fun Line(n: String, first: Boolean = false, last: Boolean = false, logo: Boolean = true, card: Boolean = true, side: @Composable () -> Unit = {}, end: @Composable () -> Unit = { More() }) =
        Row((if (card) Modifier.tachiCardRow(first, last) else Modifier).fillMaxWidth().height(48.dp).padding(start = if (logo && card) 10.dp else if (card) 16.dp else edge, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (logo) { Logo(n, 28.dp); Spacer(Modifier.width(12.dp)) }
            Text(n, style = Y.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp)); side(); end()
        }
    @Composable private fun One() {
        Title("Repositórios", true)
        Line("Costa", true, logo = false); Line("Prateleira Azul", logo = false); Line("Porto Velho", last = true, logo = false, side = { Side("Não respondeu", true) }, end = { Act("refresh") })
        Title("Pendentes")
        Line("Estúdio Maré", true, side = { Side("Não confiável", true); Spacer(Modifier.width(4.dp)) }, end = { Word("Confiar") }); Line("Porto Scans", last = true, side = { Side("4 obras sem fonte", true); Spacer(Modifier.width(4.dp)) }, end = { Word("Migrar") })
        Title("Instaladas")
        Line("Ilha Scans", true); Line("Novelário"); Line("Biblioteca Popular do Bairro Alto"); Line("Mu"); Line("Estação Norte", side = { Side("3 idiomas") }); Line("Harbor Reads", side = { Side("Inglês") }); Line("Pastas locais", last = true)
    }
    private val cat = listOf("Ancoradouro", "Farol Comics", "Maresia", "Quadrinhos do Sertão", "Recife", "Tinta Fresca", "Ventania", "Meia-noite")
    @Composable private fun OneCat() { Flat("Português"); cat.forEach { n -> Line(n, card = false, side = { if (n == "Recife" || n == "Meia-noite") Adult() else if (n == "Tinta Fresca") Side("Novels") }, end = { Act("download") }) }; Flat("Todos os idiomas"); Line("Bússola", card = false, end = { Act("download") }) }

    // 2. Without cards: a bigger icon, and what the person has from each
    @Composable private fun Open2(n: String, note: String?, bad: Boolean = false, end: @Composable () -> Unit = { More() }) = Row(Modifier.fillMaxWidth().height(62.dp).padding(start = M, end = 2.dp + M / 2), verticalAlignment = Alignment.CenterVertically) {
        Logo(n, 44.dp); Column(Modifier.weight(1f).padding(horizontal = 14.dp)) { Text(n, style = Y.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis); if (note != null) Side(note, bad) }; end()
    }
    @Composable private fun Shelf1(n: String, vararg l: String, bad: Boolean = false) = Column(Modifier.width(136.dp).clip(MaterialTheme.shapes.large).background(C.surfaceContainerHigh).padding(14.dp, 12.dp)) {
        if (bad) Box(Modifier.height(28.dp), Alignment.CenterStart) { Icon(vec("refresh"), null, Modifier.size(24.dp), tint = C.error) } else Row(Modifier.height(28.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { l.forEach { Logo(it, 28.dp) } }
        Text(n, style = Y.titleSmall, modifier = Modifier.padding(top = 10.dp), maxLines = 1); if (bad) Side("Não respondeu", true) else Spacer(Modifier.height(18.dp))
    }
    @Composable private fun Loose() {
        Flat("Repositórios", true)
        Row(Modifier.padding(start = M).wrapContentWidth(Alignment.Start, true), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Shelf1("Costa", "Ilha Scans", "Mu", "Estação Norte"); Shelf1("Prateleira Azul", "Novelário"); Shelf1("Porto Velho", bad = true) }
        Spacer(Modifier.height(8.dp)); Flat("Pendentes")
        Open2("Estúdio Maré", "Não confiável", true) { Btn("Confiar") }; Open2("Porto Scans", "4 obras sem fonte", true) { Btn("Migrar") }
        Flat("Instaladas")
        Open2("Ilha Scans", "31 obras"); Open2("Novelário", "8 novels"); Open2("Biblioteca Popular do Bairro Alto", "Nenhuma obra ainda"); Open2("Mu", "2 obras"); Open2("Estação Norte", "12 obras")
    }
    @Composable private fun LooseCat() { Flat("Português"); cat.forEach { n -> Open2(n, if (n == "Recife" || n == "Meia-noite") "Só para adultos" else if (n == "Tinta Fresca") "Novels" else null) { Btn("Instalar") } }; Flat("Todos os idiomas"); Open2("Bússola", null) { Btn("Instalar") } }

    // 3. Two to a row
    @Composable private fun Tile(n: String, m: Modifier, note: String? = null, bad: Boolean = false, color: Color = C.surfaceContainerHigh, lead: (@Composable () -> Unit)? = null, end: @Composable () -> Unit = {}) = Row(m.height(56.dp).clip(RoundedCornerShape(12.dp)).background(color), verticalAlignment = Alignment.CenterVertically) {
        if (lead == null) Logo(n, 56.dp, androidx.compose.ui.graphics.RectangleShape) else lead()
        Column(Modifier.weight(1f).padding(start = 10.dp, end = 6.dp)) { Text(n, style = Y.labelLarge, maxLines = if (note == null) 2 else 1, overflow = TextOverflow.Ellipsis); if (note != null) Side(note, bad) }; end()
    }
    @Composable private fun Two(vararg t: @Composable (Modifier) -> Unit) = t.toList().chunked(2).forEach { p -> Row(Modifier.padding(horizontal = M, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { p.forEach { it(Modifier.weight(1f)) }; if (p.size == 1) Spacer(Modifier.weight(1f)) } }
    @Composable private fun Quad(vararg l: String) = Column(Modifier.size(56.dp).background(C.surfaceContainerHighest)) { l.toList().chunked(2).forEach { r -> Row { r.forEach { Logo(it, 28.dp, androidx.compose.ui.graphics.RectangleShape) } } } }
    @Composable private fun Sign(i: String, bad: Boolean = false) = Box(Modifier.size(56.dp).background(C.surfaceContainerHighest), Alignment.Center) { Icon(vec(i), null, tint = if (bad) C.error else C.onSurfaceVariant) }
    @Composable private fun Pairs() {
        Title("Repositórios", true)
        Two({ Tile("Costa", it, lead = { Quad("Ilha Scans", "Mu", "Estação Norte", "Harbor Reads") }) }, { Tile("Prateleira Azul", it, lead = { Logo("Novelário", 56.dp, androidx.compose.ui.graphics.RectangleShape) }) }, { Tile("Porto Velho", it, "Não respondeu", true, lead = { Sign("refresh", true) }) })
        Title("Pendentes")
        Two({ Tile("Estúdio Maré", it, "Confiar", true) }, { Tile("Porto Scans", it, "Migrar 4 obras", true) })
        Title("Instaladas")
        Two({ Tile("Ilha Scans", it) }, { Tile("Novelário", it) }, { Tile("Biblioteca Popular do Bairro Alto", it) }, { Tile("Mu", it) }, { Tile("Estação Norte", it, "3 idiomas") }, { Tile("Harbor Reads", it, "Inglês") }, { Tile("Pastas locais", it) })
    }
    @Composable private fun PairsCat() { Flat("Português"); Two(*cat.map { n -> val f: @Composable (Modifier) -> Unit = { Tile(n, it, if (n == "Recife" || n == "Meia-noite") "+18" else if (n == "Tinta Fresca") "Novels" else null, n != "Tinta Fresca", C.surfaceContainerHighest) { Icon(vec("download"), null, Modifier.padding(end = 12.dp).size(20.dp), tint = C.onSurfaceVariant) } }; f }.toTypedArray()); Flat("Todos os idiomas"); Two({ Tile("Bússola", it, color = C.surfaceContainerHighest) { Icon(vec("download"), null, Modifier.padding(end = 12.dp).size(20.dp), tint = C.onSurfaceVariant) } }) ; Flat("Inglês"); Two({ Tile("Lighthouse Weekly", it, color = C.surfaceContainerHighest) { Icon(vec("download"), null, Modifier.padding(end = 12.dp).size(20.dp), tint = C.onSurfaceVariant) } }) }

    // 4. The history's row
    @Composable private fun Round(i: String, on: Boolean = false) = Box(Modifier.size(48.dp), Alignment.Center) { Box(Modifier.size(32.dp).clip(CircleShape).background(if (on) C.primary else C.secondaryContainer), Alignment.Center) { Icon(vec(i), null, Modifier.size(18.dp), tint = if (on) C.onPrimary else C.onSecondaryContainer) } }
    @Composable private fun Past(n: String, note: String, first: Boolean = false, last: Boolean = false, bad: Boolean = false, card: Boolean = true, end: @Composable () -> Unit = { More() }) =
        Row((if (card) Modifier.tachiCardRow(first, last) else Modifier).fillMaxWidth().height(60.dp).padding(start = if (card) 8.dp else M, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(n, 44.dp, MaterialTheme.shapes.small); Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(n, style = Y.bodyLarge.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis); if (note.isNotEmpty()) Side(note, bad) }; end()
        }
    @Composable private fun Hist() {
        Title("Repositórios", true)
        listOf("Costa" to listOf("Ilha Scans", "Mu", "Estação Norte"), "Prateleira Azul" to listOf("Novelário"), "Porto Velho" to listOf()).forEachIndexed { i, (n, l) ->
            Row(Modifier.tachiCardRow(i == 0, i == 2).fillMaxWidth().height(52.dp).padding(start = 16.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) { Text(n, style = Y.bodyLarge.copy(fontWeight = FontWeight.Medium), modifier = Modifier.weight(1f)); if (i == 2) { Side("Não respondeu", true); Act("refresh") } else { Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) { l.forEach { Logo(it, 24.dp, CircleShape) } }; More() } }
        }
        Title("Pendentes")
        Past("Estúdio Maré", "Não confiável", true, bad = true) { Btn("Confiar") }; Past("Porto Scans", "4 obras sem fonte", last = true, bad = true) { Btn("Migrar") }
        Title("Instaladas")
        Past("Ilha Scans", "31 obras", true); Past("Novelário", "8 novels"); Past("Biblioteca Popular do Bairro Alto", "Nenhuma obra ainda"); Past("Mu", "2 obras"); Past("Estação Norte", "12 obras, 3 idiomas"); Past("Harbor Reads", "5 obras, em inglês", last = true)
    }
    @Composable private fun HistCat() { Flat("Português"); cat.forEach { n -> Past(n, if (n == "Recife" || n == "Meia-noite") "Só para adultos" else if (n == "Tinta Fresca") "Novels" else "", card = false) { Round("download") } }; Flat("Todos os idiomas"); Past("Bússola", "", card = false) { Round("download") } }

    @Composable private fun Opt(t: String, bad: Boolean = false, note: String? = null, end: @Composable () -> Unit = {}) = Row(Modifier.fillMaxWidth().padding(horizontal = edge).height(48.dp), verticalAlignment = Alignment.CenterVertically) { Text(t, style = Y.bodyLarge, color = if (bad) C.error else C.onSurface, modifier = Modifier.weight(1f)); end() }
    @Composable private fun Flip(on: Boolean) = Switch(on, {}, Modifier.graphicsLayer(scaleX = .8f, scaleY = .8f), thumbContent = if (on) ({ Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }) else null)
    @Composable private fun Detail(fresh: Boolean) = Column {
        val n = if (fresh) "Ilha Scans" else "Estação Norte"
        Row(Modifier.fillMaxWidth().padding(start = edge, end = edge, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(n, 52.dp); Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(n, style = Y.titleLarge); Text(if (fresh) "31 obras na Biblioteca" else "12 obras na Biblioteca", style = Y.bodyMedium, color = C.onSurfaceVariant) }
        }
        Row(Modifier.padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = {}, modifier = Modifier.weight(1f).height(44.dp)) { Text("Abrir") }; if (fresh) Btn("Atualizar", null, Modifier.weight(1f).height(44.dp)) }
        Spacer(Modifier.height(8.dp))
        if (!fresh) { listOf("Português" to true, "Espanhol" to true, "Inglês" to false).forEach { (t, on) -> Opt(t) { Flip(on) } }; TachiDivider(Modifier.padding(vertical = 6.dp)) }
        Opt("Fixar no topo") { Flip(fresh) }; Opt("Modo anônimo") { Flip(false) }; Opt("Configurações"); Opt("Abrir o site"); Opt("Desinstalar", true)
        Text(if (fresh) "Versão 1.4.20, do repositório Costa" else "Versão 1.4.11, do repositório Costa", style = Y.bodySmall, color = C.onSurfaceVariant, modifier = Modifier.padding(start = edge, top = 6.dp, bottom = 6.dp))
    }
}
