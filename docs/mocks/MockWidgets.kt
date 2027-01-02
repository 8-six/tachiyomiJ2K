@file:Suppress("ALL")

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme

private val wShape = RoundedCornerShape(28.dp)

@Composable private fun Wid(w: Int, h: Int, pad: Int = 12, content: @Composable BoxScope.() -> Unit) =
    Box(Modifier.size(w.dp, h.dp).clip(wShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(pad.dp), content = content)

@Composable private fun Play(s: Dp = 44.dp) = Box(Modifier.size(s).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Ico("play", s * .55f, MaterialTheme.colorScheme.onPrimary) }

@Composable private fun Cov(i: Int, w: Dp, h: Dp, badge: String? = null, r: Dp = 12.dp) = Box(Modifier.size(w, h).clip(RoundedCornerShape(r))) {
    Art(i, Modifier.matchParentSize())
    if (badge != null) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 6.dp, vertical = 1.dp)) { T(badge, 11, FontWeight.Bold, MaterialTheme.colorScheme.onPrimary) }
}

@Composable private fun WHead(t: String, refresh: Boolean = true) = Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Logo(22.dp); Spacer(Modifier.width(8.dp)); T(t, 15, FontWeight.Medium, m = Modifier.weight(1f)); if (refresh) Ico("refresh", 20.dp, muted)
}

@Composable private fun Lab(t: String) = T(t, 12, FontWeight.Medium, m = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 4.dp), lines = 2)

@Composable private fun Continue21() = Wid(172, 84, 10) { Row(verticalAlignment = Alignment.CenterVertically) { Cov(2, 44.dp, 64.dp, r = 14.dp); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { T(works[2].title, 13, FontWeight.Medium, lines = 2); T("Cap. 9", 12, color = muted) } } }
@Composable private fun Continue22() = Box(Modifier.size(172.dp, 184.dp).clip(wShape)) {
    Art(2, Modifier.matchParentSize()); Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Transparent, .45f to Color.Transparent, 1f to Color.Black.copy(alpha = .82f))))
    Row(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalAlignment = Alignment.Bottom) { Column(Modifier.weight(1f)) { T(works[2].title, 14, FontWeight.Medium, Color.White, 2); T("Capítulo 9", 12, color = Color.White.copy(alpha = .85f)) }; Spacer(Modifier.width(8.dp)); Play(40.dp) }
}
@Composable private fun Continue41() = Wid(360, 84, 10) { Row(verticalAlignment = Alignment.CenterVertically) { Cov(2, 44.dp, 64.dp, r = 14.dp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T(works[2].title, 15, FontWeight.Medium); T("Capítulo 9, página 12 de 24", 12, color = muted); Spacer(Modifier.height(6.dp)); Bar(.5f) }; Spacer(Modifier.width(14.dp)); Play() } }
@Composable private fun Continue42() = Wid(360, 184, 14) {
    Row {
        Cov(2, 106.dp, 156.dp, r = 18.dp); Spacer(Modifier.width(14.dp))
        Column(Modifier.fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T(works[2].title, 16, FontWeight.Medium, lines = 2); T("Capítulo 9, página 12 de 24", 12, color = muted) }; Spacer(Modifier.width(10.dp)); Play() }
            Spacer(Modifier.height(8.dp)); Bar(.5f); Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(4, 6, 1, 7).forEach { Cov(it, 44.dp, 62.dp, r = 10.dp) } }
        }
    }
}
@Composable private fun UpRow(i: Int, t: String, time: String, got: Boolean = false, s: Dp = 48.dp) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Cov(i, s * .78f, s, r = 8.dp); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { T(works[i].title, 14, FontWeight.Medium); T(if (time.isEmpty()) t else "$t  •  $time", 12, color = muted) }
    if (time.isNotEmpty()) Ico(if (got) "check_circle" else "file_download", 22.dp, if (got) MaterialTheme.colorScheme.primary else muted, Modifier.padding(0.dp))
}
@Composable private fun Updates22() = Wid(172, 184) { Column { WHead("Novos", false); UpRow(0, "3 capítulos", "", s = 54.dp); UpRow(1, "Cap. 12", "", s = 54.dp) } }
@Composable private fun Updates42() = Wid(360, 184) { Column { WHead("Atualizações"); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { listOf(0 to "3", 1 to null, 2 to "2", 4 to null, 6 to "5").forEach { (i, b) -> Column(Modifier.width(62.dp)) { Cov(i, 62.dp, 104.dp, b, 10.dp); T(works[i].title, 11, m = Modifier.padding(top = 3.dp)) } } } } }
@Composable private fun Updates44() = Wid(360, 388) { Column { WHead("Atualizações")
    UpRow(0, "Capítulos 41 a 43", "agora", true); UpRow(1, "Capítulo 12", "há 20 min"); UpRow(2, "Capítulos 7 e 8", "há 1 h", true); UpRow(4, "Capítulo 30", "há 3 h"); UpRow(6, "Capítulos 18 a 22", "ontem"); UpRow(7, "Capítulo 2", "ontem") } }
@Composable private fun Shelf42() = Wid(360, 184) { Column { WHead("Para o ônibus", false); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { listOf(5 to "12", 3 to "4", 7 to "1").forEach { (i, b) -> Cov(i, 104.dp, 126.dp, b, 14.dp) } } } }
@Composable private fun Shelf43() = Wid(360, 286) { Column { WHead("Para o ônibus", false); listOf(listOf(5 to "12", 3 to "4", 7 to "1", 0 to null), listOf(4 to "2", 1 to null, 6 to "8", 2 to null)).forEach { r -> Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) { r.forEach { (i, b) -> Cov(i, 78.dp, 108.dp, b, 12.dp) } } } } }
@Composable private fun Today() = Wid(360, 110, 8) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { listOf(0, 1, 2, 4, 6).forEach { Cov(it, 58.dp, 87.dp, r = 8.dp) } } }

@Composable private fun Board(dark: Boolean) = TachiTheme(darkTheme = dark, dynamicColor = false) { MaterialTheme(typography = Typography()) {
    CompositionLocalProvider(LocalContentColor provides if (dark) Color(0xFFE6E8EE) else Color(0xFF1B1E26)) {
        Column(Modifier.width(408.dp).clip(RoundedCornerShape(32.dp)).background(Brush.verticalGradient(if (dark) listOf(Color(0xFF1B2433), Color(0xFF0D1118)) else listOf(Color(0xFFC9DCF5), Color(0xFFF3E7E4)))).padding(24.dp)) {
            T(if (dark) "Escuro" else "Claro", 18, FontWeight.Bold)
            @Composable fun Group(n: String, d: String) { Spacer(Modifier.height(20.dp)); T(n, 17, FontWeight.Bold); T(d, 12, color = LocalContentColor.current.copy(alpha = .75f), lines = 2) }
            Group("Hoje: só as capas", "Sem nome, sem capítulo, sem contagem"); Spacer(Modifier.height(8.dp)); Inner { Today() }
            Group("1  Continuar lendo", "Um toque e o capítulo abre na página certa")
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Column { Lab("2x2"); Inner { Continue22() } }; Column { Lab("2x1"); Inner { Continue21() } } }
            Lab("4x1"); Inner { Continue41() }; Lab("4x2, com as próximas da fila"); Inner { Continue42() }
            Group("2  Atualizações", "Substitui o de hoje. O nome, o que saiu e se já está baixado")
            Lab("2x2"); Inner { Updates22() }; Lab("4x2"); Inner { Updates42() }; Lab("4x4, rola e baixa pelo botão"); Inner { Updates44() }
            Group("3  Estante", "Uma categoria que você escolhe ao colocar. O número é o que falta ler")
            Lab("4x2"); Inner { Shelf42() }; Lab("4x3"); Inner { Shelf43() }
        }
    } } }
@Composable private fun Inner(c: @Composable () -> Unit) = CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = c)

@Composable internal fun WidgetsBoard() {
    T("Widgets", 22, FontWeight.Bold); T("Simulação com obras e capas inventadas. O tamanho da grade muda conforme a tela inicial de cada celular.", 13, color = muted, lines = 2); Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Board(false); Board(true) }
}

// ---- others

@Composable private fun Phone(h: Int, dark: Boolean = true, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.width(W).height(h.dp).clip(RoundedCornerShape(32.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2B3A55), Color(0xFF141A26)))).padding(18.dp), content = content)

@Composable private fun Tile(icon: String, t: String, s: String, on: Boolean, m: Modifier) = Row(m.height(64.dp).clip(RoundedCornerShape(if (on) 20.dp else 32.dp)).background(if (on) Color(0xFFB9CCFF) else Color(0xFF38435A)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
    val c = if (on) Color(0xFF14233F) else Color.White; Ico(icon, 22.dp, c); Spacer(Modifier.width(10.dp)); Column { T(t, 14, FontWeight.Medium, c); if (s.isNotEmpty()) T(s, 12, color = c.copy(alpha = .8f)) }
}

@Composable private fun Row2(icon: String?, art: Int?, t: String, s: String = "", end: @Composable () -> Unit = {}) = Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
    if (art != null) { Art(art, Modifier.size(36.dp).clip(CircleShape)); Spacer(Modifier.width(14.dp)) } else if (icon != null) { Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) { Ico(icon, 20.dp, MaterialTheme.colorScheme.onSecondaryContainer) }; Spacer(Modifier.width(14.dp)) }
    Column(Modifier.weight(1f)) { T(t, 14, FontWeight.Medium); if (s.isNotEmpty()) T(s, 12, color = muted) }; end()
}
@Composable private fun Panel(content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(vertical = 10.dp), content = content)
@Composable private fun Sw(on: Boolean) = Switch(on, {}, Modifier.requiredHeight(28.dp).scale(.8f))
@Composable private fun Sec(t: String) = T(t, 12, FontWeight.Bold, MaterialTheme.colorScheme.primary, m = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp))

@Composable internal fun Others() {
    T("Outras integrações", 22, FontWeight.Bold); T("Simulação. Blocos, menus e tela de bloqueio são desenhados pelo celular.", 13, color = muted)
    Pair2({
        Head("1", "Botão rápido: Modo anônimo", "Liga e desliga sem abrir o app. Android 10+; no 13+ o próprio app oferece para adicionar.")
        Phone(330) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Tile("wifi", "Wi-Fi", "Casa", true, Modifier.weight(1f)); Tile("bt", "Bluetooth", "", false, Modifier.weight(1f)) }; Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Tile("ui_incognito", "Anônimo", "Ligado", true, Modifier.weight(1f)); Tile("torch", "Lanterna", "", false, Modifier.weight(1f)) }
            Spacer(Modifier.weight(1f))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(18.dp)) { T("Adicionar às Configurações rápidas?", 15, FontWeight.Medium); Spacer(Modifier.height(10.dp)); Row(verticalAlignment = Alignment.CenterVertically) { Ico("ui_incognito", 22.dp); Spacer(Modifier.width(10.dp)); T("Modo anônimo", 14, m = Modifier.weight(1f)); T("Não", 14, FontWeight.Medium, MaterialTheme.colorScheme.primary); Spacer(Modifier.width(22.dp)); T("Adicionar", 14, FontWeight.Medium, MaterialTheme.colorScheme.primary) } }
        }
    }) {
        Head("2", "Atalhos ao segurar o ícone", "Continuar e Buscar ficam em cima. Abaixo, as obras recentes, como hoje.")
        Phone(330) {
            Spacer(Modifier.weight(1f))
            Panel { Row2("play", null, "Continuar ${works[2].title}"); Row2("search", null, "Buscar"); Row2(null, 4, works[4].title); Row2(null, 6, works[6].title) }
            Spacer(Modifier.height(12.dp)); Box(Modifier.padding(start = 14.dp)) { Logo(54.dp) }
        }
    }
    Pair2({
        Head("3", "Obra na tela inicial", "No menu da obra: Adicionar à tela inicial. O ícone é a capa e abre direto nela.")
        Phone(330) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { listOf(0, 2, 7).forEach { i -> Column(Modifier.width(84.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box { Art(i, Modifier.size(58.dp).clip(CircleShape)); Box(Modifier.align(Alignment.BottomEnd)) { Logo(20.dp) } }; T(works[i].title, 12, color = Color.White, m = Modifier.padding(top = 4.dp)) } } }
            Spacer(Modifier.weight(1f))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) { T("Adicionar à tela inicial", 15, FontWeight.Medium); Spacer(Modifier.height(12.dp)); Art(7, Modifier.size(58.dp).clip(CircleShape)); T(works[7].title, 12, m = Modifier.padding(top = 4.dp)); Spacer(Modifier.height(10.dp)); Row { T("Cancelar", 14, FontWeight.Medium, MaterialTheme.colorScheme.primary); Spacer(Modifier.width(40.dp)); T("Adicionar", 14, FontWeight.Medium, MaterialTheme.colorScheme.primary) } }
        }
    }) {
        Head("4", "Tela de bloqueio", "Novo ajuste: esconder os nomes só com a tela bloqueada. O download ao vivo aparece aqui no Android 16+.")
        Phone(330) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { T("14:52", 50, FontWeight.Light, Color.White); T("sex., 1 de jan.", 14, color = Color.White) }
            Spacer(Modifier.weight(1f))
            Box(Modifier.requiredWidth(364.dp)) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { LockLive(); LockPrivate() } }
        }
    }
    Pair2({
        Head("5", "Aviso por obra", "No menu da obra. Serve para aquela que você quer saber na hora e para a que avisa demais.")
        Panel { T("Avisar capítulos novos", 16, FontWeight.Medium, m = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)); listOf("Na hora" to "Aviso normal, com a capa", "Em silêncio" to "Aparece na lista, sem chamar atenção", "Não avisar" to "Continua na aba Atualizações").forEachIndexed { i, (a, b) -> Row2(null, null, a, b) { RadioButton(i == 0, {}) } } }
    }) {
        Head("6", "Canais nos ajustes do Android", "Agrupados, para desligar só o que não interessa.")
        Panel { Sec("Biblioteca"); Row2(null, null, "Capítulos novos") { Sw(true) }; Row2(null, null, "Erros ao atualizar") { Sw(true) }; Sec("Downloads"); Row2(null, null, "Andamento") { Sw(true) }; Row2(null, null, "Erros e prontos") { Sw(true) }; Sec("App"); Row2(null, null, "Versões e extensões") { Sw(false) } }
    }
}

@Composable private fun LockLive() = Row(Modifier.fillMaxWidth().clip(cardShape).background(notifBg).padding(14.dp)) { Logo(); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T("Baixando 3 de 8 capítulos", 14, FontWeight.Medium); Segments(8, 2.5f) } }
@Composable private fun LockPrivate() = Row(Modifier.fillMaxWidth().clip(cardShape).background(notifBg).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Logo(); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { T("4 obras com capítulos novos", 14, FontWeight.Medium); T("Desbloqueie para ver quais", 13, color = muted) }; Ico("lock", 18.dp, muted) }
