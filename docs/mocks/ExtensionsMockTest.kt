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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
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

    private enum class Novel { TAG, MARK }
    private var novel = Novel.TAG
    private fun tag(name: String, dark: Boolean = true, body: @Composable () -> Unit) { novel = Novel.TAG; shot(name, dark, body) }
    private fun mark(name: String, dark: Boolean = true, body: @Composable () -> Unit) { novel = Novel.MARK; shot(name, dark, body) }

    // 1: "Novel" is a tag, as +18 is. 2: it is the mark that the library draws on a cover.
    @Test fun e1() = tag("e1") { Page(more) { One() } }
    @Test fun e1o() = tag("e1o") { Page(moreOpen, 564.dp, { One() }) { Catalog() } }
    @Test fun e1d() = tag("e1d") { Page(more, -1.dp, { One() }) { Detail("Novelário", "8 novels na Biblioteca", "1.2.0", update = true) } }
    @Test @Config(qualifiers = "+notnight") fun e1l() = tag("e1l", false) { Page(fresh) { One() } }
    @Test fun e2() = mark("e2") { Page(more) { One() } }
    @Test fun e2o() = mark("e2o") { Page(moreOpen, 564.dp, { One() }) { Catalog() } }
    @Test fun e2d() = mark("e2d") { Page(more, -1.dp, { One() }) { Detail("Novelário", "8 novels na Biblioteca", "1.2.0", update = true) } }
    @Test @Config(qualifiers = "+notnight") fun e2l() = mark("e2l", false) { Page(fresh) { One() } }

    // The same in both: without an update, and with many languages.
    @Test fun m1() = tag("m1") { Page(more, -1.dp, { One() }) { Detail("Estação Norte", "12 obras na Biblioteca", "1.4.11", langs = "Português e inglês") } }
    @Test fun m2() = tag("m2") { Page(more, -1.dp, { One() }) { Languages() } }
    @Test @Config(qualifiers = "+notnight") fun m1l() = tag("m1l", false) { Page(more, -1.dp, { One() }) { Detail("Estação Norte", "12 obras na Biblioteca", "1.4.11", langs = "Português e inglês") } }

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
    private val novels = setOf("Novelário", "Tinta Fresca"); private val adults = setOf("Mu", "Recife", "Meia-noite")
    @Composable private fun Tag(t: String, c: Color) = Text(t, style = Y.labelSmall, color = c, maxLines = 1, modifier = Modifier.border(1.dp, c.copy(.5f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 1.dp))
    @Composable private fun Tags(n: String) { if (n in novels && novel == Novel.TAG) Tag("Novel", C.primary); if (n in adults) Tag("+18", C.error) }

    /** The library's mark of a novel, on the corner of the icon. */
    @Composable private fun Pic(n: String, size: Dp) = Box {
        Logo(n, size)
        if (n in novels && novel == Novel.MARK) Box(Modifier.align(Alignment.BottomEnd).offset(5.dp, 5.dp).size(size * .3f + 8.dp).background(C.primary, MaterialShapes.Cookie9Sided.toShape()), Alignment.Center) { Icon(vec("book"), null, Modifier.size((size * .3f + 8.dp) / 2), tint = C.onPrimary) }
    }

    /** The chapter's row: the same height, edges, texts and place for its control. */
    @Composable private fun Line(n: String, first: Boolean = false, last: Boolean = false, logo: Boolean = true, card: Boolean = true, note: String? = null, bad: Boolean = false, end: @Composable () -> Unit = { More() }) =
        Row((if (card) Modifier.tachiCardRow(first, last) else Modifier).fillMaxWidth().heightIn(min = 56.dp).padding(start = if (card) 16.dp else edge, end = if (card) 4.dp else M), verticalAlignment = Alignment.CenterVertically) {
            if (logo) { Pic(n, 32.dp); Spacer(Modifier.width(14.dp)) }
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(n, style = Y.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false)); Tags(n) }
                if (note != null) Side(note, bad)
            }
            Spacer(Modifier.width(10.dp)); end()
        }
    @Composable private fun One() {
        Title("Repositórios", true)
        Line("Costa", true, logo = false); Line("Prateleira Azul", logo = false); Line("Porto Velho", last = true, logo = false, note = "Não respondeu", bad = true, end = { Act("refresh") })
        Title("Pendentes")
        Line("Estúdio Maré", true, note = "Não confiável", bad = true, end = { Word("Confiar") }); Line("Porto Scans", last = true, note = "4 obras sem fonte", bad = true, end = { Word("Migrar") })
        Title("Instaladas")
        Line("Novelário", true); Line("Mu"); Line("Ilha Scans"); Line("Biblioteca Popular do Bairro Alto"); Line("Estação Norte", last = true)
    }
    private val cat = listOf("Ancoradouro", "Farol Comics", "Maresia", "Quadrinhos do Sertão", "Recife", "Tinta Fresca", "Ventania", "Meia-noite")
    @Composable private fun Catalog() { Flat("Português"); cat.forEach { n -> Line(n, card = false, end = { Act("download") }) }; Flat("Todos os idiomas"); Line("Bússola", card = false, end = { Act("download") }) }

    @Composable private fun Half(m: Modifier, shape: androidx.compose.ui.graphics.Shape, bg: Color, fg: Color, body: @Composable () -> Unit) = Box(m.height(48.dp).clip(shape).background(bg), Alignment.Center) { CompositionLocalProvider(LocalContentColor provides fg) { body() } }
    /** Update alone on top; under it, open and uninstall as one group. */
    @Composable private fun Buttons(update: Boolean) = Column(Modifier.padding(horizontal = edge), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val out = 24.dp; val inn = 6.dp
        if (update) Half(Modifier.fillMaxWidth(), RoundedCornerShape(out), C.primary, C.onPrimary) { Text("Atualizar", style = Y.labelLarge) }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Half(Modifier.weight(1f), RoundedCornerShape(out, inn, inn, out), if (update) C.secondaryContainer else C.primary, if (update) C.onSecondaryContainer else C.onPrimary) { Text("Abrir", style = Y.labelLarge) }
            Half(Modifier.width(64.dp), RoundedCornerShape(inn, out, out, inn), C.surfaceContainerHighest, C.error) { Icon(vec("delete_outline"), null, Modifier.size(22.dp)) }
        }
    }
    @Composable private fun Opt(t: String, note: String? = null, end: @Composable () -> Unit = {}) = Row(Modifier.fillMaxWidth().padding(horizontal = edge).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(t, style = Y.bodyLarge); if (note != null) Side(note) }; end() }
    @Composable private fun Flip(on: Boolean) = Switch(on, {}, Modifier.graphicsLayer(scaleX = .8f, scaleY = .8f), thumbContent = if (on) ({ Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }) else null)
    @Composable private fun Next() = Icon(vec("down"), null, Modifier.padding(end = 12.dp).rotate(-90f), tint = C.onSurfaceVariant)
    @Composable private fun Detail(n: String, works: String, version: String, langs: String? = null, update: Boolean = false) = Column {
        Row(Modifier.fillMaxWidth().padding(start = edge, end = edge, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Pic(n, 52.dp); Column(Modifier.weight(1f).padding(start = 16.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text(n, style = Y.titleLarge); Tags(n) }; Text(works, style = Y.bodyMedium, color = C.onSurfaceVariant) }
        }
        Buttons(update); Spacer(Modifier.height(10.dp))
        if (langs != null) Opt("Idiomas", langs) { Next() }
        Opt("Fixar no topo") { Flip(update) }; Opt("Modo anônimo") { Flip(false) }; Opt("Configurações"); Opt("Abrir o site")
        Text("Versão $version, do repositório Costa", style = Y.bodySmall, color = C.onSurfaceVariant, modifier = Modifier.padding(start = edge, top = 6.dp, bottom = 6.dp))
    }
    /** The languages are a page of the same drawer, with what is on first. */
    @Composable private fun Languages() = Column {
        Row(Modifier.fillMaxWidth().padding(start = edge - 12.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) { TachiIconButton(icon = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "", onClick = {}); Spacer(Modifier.width(4.dp)); Text("Idiomas", style = Y.titleMedium) }
        listOf("Inglês", "Português").forEach { Opt(it) { Flip(true) } }; TachiDivider(Modifier.padding(vertical = 6.dp))
        listOf("Alemão", "Árabe", "Búlgaro", "Catalão", "Chinês", "Coreano", "Espanhol", "Francês").forEach { Opt(it) { Flip(false) } }
    }
}
