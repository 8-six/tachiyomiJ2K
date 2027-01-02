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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign

@OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class, ExperimentalLayoutApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w411dp-h891dp-night-360dpi", fontScale = 0.9f)
class RecentsMockTest {
    @get:Rule val rule = createComposeRule()
    private fun shot(name: String, dark: Boolean = true, content: @Composable () -> Unit) {
        rule.setContent { TachiTheme(darkTheme = dark, dynamicColor = false) { Surface(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) { content() } } } }
        rule.waitForIdle()
        captureScreenRoboImage(mockFile(name))
    }

    @Test fun a1() = shot("a1") { Recents(0) { Summary() } }
    @Test fun a1r() = shot("a1r") { Recents(0) { Up(330.dp) { Summary() } } }
    @Test fun a2() = shot("a2") { Recents(1) { New() } }
    @Test fun a3() = shot("a3") { Recents(2) { Past() } }
    @Test fun b1() = shot("b1") { Recents(0, two) { Tomorrow(false); New() } }
    @Test fun b1o() = shot("b1o") { Recents(0, two) { Tomorrow(true); New() } }
    @Test fun b2() = shot("b2") { Recents(1, two) { Past() } }
    @Test @Config(qualifiers = "+notnight") fun b1l() = shot("b1l", false) { Recents(0, two) { Tomorrow(false); New() } }
    @Test fun g1() = shot("g1") { Recents(0, none, actions = { Act("history") }) { Days() } }
    @Test fun g1r() = shot("g1r") { Recents(0, none, actions = { Act("history") }) { Up(300.dp) { Days() } } }
    @Test @Config(qualifiers = "+notnight") fun a1l() = shot("a1l", false) { Recents(0) { Summary() } }
    @Test @Config(qualifiers = "+notnight") fun g1l() = shot("g1l", false) { Recents(0, none, actions = { Act("history") }) { Days() } }
    @Test fun q1() = shot("q1") { busy = true; Recents(0, strip = { Strip("Receitas de Dona Turmalina, cap. 12", "3 de 8", progress = .33f) { Act("pause") } }) { Summary() } }
    @Test fun q2() = shot("q2") { busy = true; Recents(0, strip = { Strip("Baixando", "3 de 8", progress = .33f) { Act("pause") } }, open = { ByChapter() }) { Summary() } }
    @Test fun q3() = shot("q3") { busy = true; Recents(0, strip = { Strip("Baixando", "3 de 8", progress = .33f) { Act("pause") } }, open = { ByWork() }) { Summary() } }
    @Test fun q4() = shot("q4") { Recents(0, open = { Text("Nada baixando", style = S.bodyMedium, color = C.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), textAlign = TextAlign.Center) }) { Summary() } }
    @Test @Config(qualifiers = "+notnight") fun q5() = shot("q5", false) { Recents(0, strip = { Strip("Esperando o Wi-Fi", "3 de 8", progress = .33f) { Hint("wifi") } }, open = { ByChapter(true) }) { Summary() } }

    private val three = listOf("Resumo", "Novos", "Histórico"); private val two = listOf("Novos", "Histórico"); private val none = listOf<String>()
    private fun dl(s: eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus, p: Float = 0f) = eu.kanade.tachiyomi.domain.download.ChapterDownload(s, p)
    private val D = eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus.DOWNLOADED; private val N = eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus.NOT_DOWNLOADED
    private var busy = false
    @Composable private fun Dl(k: Int = 0) = ChapterDownloadButton(download = if (k == 1) dl(D) else if (k == 2 && busy) dl(eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus.DOWNLOADING, .62f) else if (k == 3 && busy) dl(eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus.QUEUED) else dl(N), onAction = {})
    private val C @Composable get() = MaterialTheme.colorScheme
    private val S @Composable get() = MaterialTheme.typography
    private val M @Composable get() = TachiTokens.CardMargin
    private val edge @Composable get() = TachiTokens.ListHorizontalMargin
    @Composable private fun Up(y: Dp, b: @Composable () -> Unit) = Box(Modifier.offset(y = -y)) { Column { b() } }

    @Composable private fun Recents(tab: Int, tabs: List<String> = three, strip: (@Composable () -> Unit)? = null, open: (@Composable () -> Unit)? = null, actions: @Composable () -> Unit = {}, body: @Composable () -> Unit) = Box(Modifier.fillMaxSize()) {
        Column(Modifier.clipToBounds()) {
            TachiTabHeader(title = "Recentes", scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(), actions = { actions(); More() }) { Search("Pesquisar em Recentes", it) }
            if (tabs.isNotEmpty()) TachiTabRow(selectedTabIndex = tab, containerColor = Color.Transparent) { tabs.forEachIndexed { i, t -> TachiTab(selected = i == tab, onClick = {}, label = t) } } else Spacer(Modifier.height(4.dp))
            Cut { body() }
        }
        if (open != null) Box(Modifier.fillMaxSize().background(Color.Black.copy(.32f)))
        Column(Modifier.align(Alignment.BottomCenter)) { Drawer(1f, strip ?: { Handle(); Spacer(Modifier.height(10.dp)) }, open); Nav(1) }
    }

    // The app's own rows, as RecentsWorkRow and RecentsChildRow draw them.
    @Composable private fun Pic(i: Int) = Art(i, Modifier.size(34.dp, 48.dp).clip(MaterialTheme.shapes.small).border(1.dp, C.outlineVariant, MaterialTheme.shapes.small))
    @Composable private fun Work(i: Int, line: String, first: Boolean = false, last: Boolean = false, read: Boolean = false, m: Modifier = Modifier, card: Boolean = true, bar: Float? = null, bad: Boolean = false, end: @Composable RowScope.() -> Unit = {}) = Row((if (card) m.tachiCardRow(first, last) else m).fillMaxWidth().padding(start = if (card) 8.dp else edge, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).alpha(if (read) .5f else 1f).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Pic(i); Column(Modifier.padding(horizontal = 12.dp)) {
                Text(works[i].title, style = S.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(line, style = S.bodySmall, color = if (bad) C.error else C.onSurfaceVariant, maxLines = 1)
                if (bar != null) LinearProgressIndicator({ bar }, Modifier.padding(top = 5.dp).fillMaxWidth().height(3.dp), drawStopIndicator = {}, gapSize = 0.dp)
            }
        }; end()
    }
    @Composable private fun Child(line: String, last: Boolean = false, end: @Composable () -> Unit) = TachiCardDepth(isOpened = true) { Row(Modifier.tachiCardRow(false, last).fillMaxWidth().height(48.dp).padding(start = 54.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(line, style = S.bodySmall, color = C.onSurfaceVariant, modifier = Modifier.weight(1f)); end() } }
    @Composable private fun Title(t: String, link: String? = null) = TachiSectionTitle(title = t, action = { if (link != null) TachiTextButton(onClick = {}, modifier = Modifier.padding(end = 4.dp)) { Text(link) } })
    @Composable private fun Fold(up: Boolean = false) = Icon(vec(if (up) "up" else "down"), null, Modifier.padding(end = 12.dp), tint = if (up) C.primary else C.onSurfaceVariant)

    @Composable private fun Summary() {
        Title("Continuar lendo")
        Work(0, "Capítulo 42, página 18", true) { Go() }; Work(4, "Capítulo 9, página 6") { Go() }; Work(6, "Capítulo 120, página 30", last = true) { Go() }
        Title("Novos")
        Work(1, "Capítulos 11 a 13", true) { Fold(); Dl(2) }; Work(2, "Capítulo 88") { Dl(3) }; Work(5, "Capítulo 31", last = true) { Dl(1) }
        Title("Próximos", "Ver todos")
        Day("Sáb", "2", 3 to "Capítulo 8", 0 to "Capítulo 44"); Day("Dom", "3", 6 to "Capítulo 121"); Day("Seg", "4", 1 to "Capítulo 14", 7 to "Capítulo 4")
    }
    @Composable private fun Day(d: String, n: String, vararg w: Pair<Int, String>) = Row(Modifier.padding(start = M, bottom = 8.dp)) { When(d, n); Column(Modifier.weight(1f)) { w.forEachIndexed { i, (k, t) -> Work(k, t, i == 0, i == w.size - 1, m = Modifier.padding(start = 0.dp)) } } }
    @Composable private fun When(d: String, n: String, on: Boolean = false) = Column(Modifier.width(36.dp).padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(d, style = S.labelSmall, color = if (on) C.primary else C.onSurface); Text(n, style = S.titleMedium, color = if (on) C.primary else C.onSurface) }
    @Composable private fun New() {
        Title("Hoje")
        Work(1, "Capítulos 11 a 13", true) { Fold(true); Dl(2) }; Child("Capítulo 13") { Dl() }; Child("Capítulo 12") { Dl() }; Child("Capítulo 11") { Dl(1) }; Work(2, "Capítulo 88", last = true) { Dl() }
        Title("Ontem")
        Work(5, "Capítulo 31", true) { Dl(1) }; Work(0, "Capítulo 43") { Dl() }; Work(7, "Capítulo 3", last = true, read = true) { Dl(1) }
        Title("30 de dezembro"); Work(3, "Capítulo 7", true, true) { Dl() }
    }
    @Composable private fun Past() {
        Title("Hoje")
        Work(0, "Capítulo 42, página 18", true) { Go() }; Work(4, "Capítulos 7 a 9") { Fold(true); Go() }; Child("Capítulo 9, página 6") { Text("14:32", style = S.bodySmall, color = C.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp)) }; Child("Capítulo 8") { Text("14:10", style = S.bodySmall, color = C.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp)) }; Child("Capítulo 7", true) { Text("13:51", style = S.bodySmall, color = C.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp)) }
        Title("Ontem")
        Work(6, "Capítulo 120, página 30", true) { Go() }; Work(7, "Capítulo 3", last = true) { Go() }
        Title("28 de dezembro"); Work(3, "Capítulo 6", true) { Go() }; Work(5, "Capítulo 30", last = true) { Go() }
    }
    @Composable private fun Tomorrow(open: Boolean) {
        Title("Amanhã", "Ver todos")
        Row(Modifier.tachiCardRow(true, !open).fillMaxWidth().padding(start = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) { Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy((-22).dp)) { Pic(3); Pic(0) }; Text("Robô de quintal e A faroleira de Marimbá", style = S.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 12.dp)); Fold(open) }
        if (open) TachiCardDepth(isOpened = true) { Work(3, "Capítulo 8"); Work(0, "Capítulo 44", last = true) }
    }
    @Composable private fun Days() {
        Title("Janeiro", "Próximos")
        Mixed("Sáb", "2") { Work(3, "Capítulo 8", true); Work(0, "Capítulo 44", last = true) }
        Mixed("Hoje", "1", true) { Work(1, "Capítulos 11 a 13", true) { Dl(2) }; Work(2, "Capítulo 88") { Dl() }; Work(4, "Capítulo 9, página 6", last = true) { Go() } }
        Title("Dezembro")
        Mixed("Qui", "31") { Work(5, "Capítulo 31", true) { Dl(1) }; Work(0, "Capítulo 42, página 18") { Go() }; Work(7, "Capítulo 3", last = true, read = true) { Dl(1) } }
        Mixed("Qua", "30") { Work(3, "Capítulo 7", true) { Dl() }; Work(6, "Capítulo 120, página 30", last = true) { Go() } }
        Mixed("Ter", "29") { Work(5, "Capítulo 30", true, true) { Dl(1) } }
        Mixed("Seg", "28") { Work(3, "Capítulo 6", true, true, true) { Dl(1) } }
    }
    @Composable private fun Mixed(d: String, n: String, on: Boolean = false, b: @Composable () -> Unit) = Row(Modifier.padding(start = M, bottom = 8.dp)) { When(d, n, on); Column(Modifier.weight(1f)) { b() } }

    @Composable private fun ByChapter(wait: Boolean = false) = Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        listOf(1 to "Capítulo 12", 1 to "Capítulo 13", 2 to "Capítulo 88", 5 to "Capítulo 32", 5 to "Capítulo 33", 5 to "Capítulo 34").forEachIndexed { k, (i, t) -> Work(i, t, card = false, bar = if (k == 0) .62f else null) { Act("close") } }
        Box(Modifier.padding(start = edge - 12.dp)) { Word("Cancelar tudo") }
    }
    @Composable private fun ByWork() = Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Work(1, "Capítulos 12 e 13", card = false, bar = .4f) { Act("close") }; Work(2, "Capítulo 88", card = false) { Act("close") }; Work(5, "Capítulos 32 a 34", card = false) { Act("close") }
        Box(Modifier.padding(start = edge - 12.dp)) { Word("Cancelar tudo") }
    }
}
