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

internal val W = 392.dp
internal val cardShape = RoundedCornerShape(24.dp)
internal val notifBg @Composable get() = if (MaterialTheme.colorScheme.surface.luminance() < .5f) Color(0xFF23262C) else Color(0xFFFBFBFF)
internal val red @Composable get() = MaterialTheme.colorScheme.error

@Composable internal fun Logo(s: Dp = 24.dp) = Box(Modifier.size(s).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Ico("logo", s * .62f, MaterialTheme.colorScheme.onPrimary) }

@Composable internal fun Chevron(open: Boolean) = Box(Modifier.size(width = 24.dp, height = 20.dp).clip(CircleShape).background(muted.copy(alpha = .14f)), contentAlignment = Alignment.Center) { Ico(if (open) "up" else "down", 16.dp, muted) }

@Composable internal fun Large(art: Int?, icon: String? = null, s: Dp = 48.dp) {
    if (art != null) Art(art, Modifier.size(s).clip(RoundedCornerShape(8.dp)))
    else if (icon != null) Box(Modifier.size(s).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) { Ico(icon, s * .5f, MaterialTheme.colorScheme.onSecondaryContainer) }
}

/** The standard template, collapsed: small icon, title and time, one line of text, large icon, expand mark. */
@Composable internal fun Closed(title: String, text: String, art: Int? = null, icon: String? = null, time: String = "agora", bar: Float? = null, hasChevron: Boolean = true, count: Int? = null, body: (@Composable () -> Unit)? = null) {
    Row(Modifier.width(W).clip(cardShape).background(notifBg).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Logo(); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) { T(title, weight = FontWeight.Medium, m = Modifier.weight(1f, false)); T("  •  $time", 12, color = muted) }
            if (body != null) body() else T(text, color = muted)
            if (bar != null) { Spacer(Modifier.height(8.dp)); Bar(bar) }
        }
        if (art != null || icon != null) { Spacer(Modifier.width(12.dp)); Large(art, icon) }
        if (hasChevron) { Spacer(Modifier.width(12.dp)); if (count != null) { T("$count", 12, color = muted); Spacer(Modifier.width(4.dp)) }; Chevron(false) }
    }
}

@Composable internal fun Bar(v: Float) = Row(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)) {
    Box(Modifier.weight(v).fillMaxHeight().background(MaterialTheme.colorScheme.primary)); if (v < 1f) Box(Modifier.weight(1f - v).fillMaxHeight().background(MaterialTheme.colorScheme.primary.copy(alpha = .22f)))
}

/** The same template, expanded. */
@Composable internal fun Open(title: String, sub: String = "Tachi", time: String = "agora", art: Int? = null, icon: String? = null, actions: List<String> = emptyList(), pill: Boolean = false, live: Boolean = false, big: (@Composable () -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.width(W).clip(cardShape).background(notifBg)) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp), verticalAlignment = Alignment.Top) {
            Logo(); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                T("$sub  •  $time", 12, color = muted, m = Modifier.padding(top = 3.dp, bottom = 5.dp))
                T(title, weight = FontWeight.Medium, lines = 2)
                body()
            }
            if (art != null || icon != null) { Spacer(Modifier.width(12.dp)); Large(art, icon) }
            if (!live) { Spacer(Modifier.width(12.dp)); Box(Modifier.padding(top = 2.dp)) { Chevron(true) } }
        }
        big?.invoke()
        if (actions.isEmpty()) Spacer(Modifier.height(14.dp))
        else if (pill) Row(Modifier.padding(start = 54.dp, top = 12.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            actions.forEach { Box(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 16.dp, vertical = 8.dp)) { T(it, 13, FontWeight.Medium, MaterialTheme.colorScheme.onSecondaryContainer) } }
        } else Row(Modifier.padding(start = 42.dp, top = 6.dp, bottom = 6.dp)) {
            actions.forEach { T(it, 13, FontWeight.Medium, MaterialTheme.colorScheme.primary, m = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) }
        }
    }
}

@Composable internal fun Lines(vararg l: Pair<String, String>) = l.forEach { (a, b) -> Row { if (a.isNotEmpty()) T("$a  ", 13, FontWeight.Medium); T(b, 13, color = muted) } }

/** ProgressStyle: one segment per chapter, the tracker icon at the current point, red points where something failed. */
@Composable internal fun Segments(total: Int, done: Float, tracker: String = "file_download", fails: List<Int> = emptyList()) {
    val on = MaterialTheme.colorScheme.primary; val err = red
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 12.dp).height(22.dp)) {
        val full = maxWidth; val gap = 3.dp; val seg = (full - gap * (total - 1)) / total
        Row(Modifier.align(Alignment.CenterStart), horizontalArrangement = Arrangement.spacedBy(gap)) {
            repeat(total) { k ->
                val f = (done - k).coerceIn(0f, 1f)
                Row(Modifier.width(seg).height(8.dp).clip(RoundedCornerShape(4.dp)).background(on.copy(alpha = .24f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(on)) }
            }
        }
        fails.forEach { k -> Box(Modifier.align(Alignment.CenterStart).offset(x = (seg + gap) * k + seg / 2 - 5.dp).size(10.dp).clip(CircleShape).background(notifBg).padding(1.5.dp).clip(CircleShape).background(err)) }
        Box(Modifier.align(Alignment.CenterStart).offset(x = full * (done / total) - 11.dp).size(22.dp).clip(CircleShape).background(on), contentAlignment = Alignment.Center) { Ico(tracker, 14.dp, MaterialTheme.colorScheme.onPrimary) }
    }
}

@Composable internal fun StatusChip(text: String, icon: String = "file_download") = Row(Modifier.width(W).clip(RoundedCornerShape(14.dp)).background(Color(0xFF15171B)).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    T("14:52", 13, FontWeight.Medium, Color.White); Spacer(Modifier.width(8.dp))
    Row(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) { Ico(icon, 14.dp, MaterialTheme.colorScheme.onPrimary); Spacer(Modifier.width(4.dp)); T(text, 12, FontWeight.Medium, MaterialTheme.colorScheme.onPrimary) }
    Spacer(Modifier.weight(1f)); Ico("wifi", 15.dp, Color.White); Spacer(Modifier.width(6.dp)); T("81%", 12, color = Color.White)
}

@Composable internal fun Head(n: String, title: String, note: String) = Column(Modifier.padding(top = 26.dp, bottom = 10.dp)) { T("$n  $title", 17, FontWeight.Bold); T(note, 13, color = muted, lines = 2) }

@Composable internal fun Pair2(a: @Composable ColumnScope.() -> Unit, b: @Composable ColumnScope.() -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
    Column(Modifier.width(W), verticalArrangement = Arrangement.spacedBy(8.dp), content = a); Column(Modifier.width(W), verticalArrangement = Arrangement.spacedBy(8.dp), content = b)
}
@Composable internal fun Cap(t: String) = T(t, 12, FontWeight.Medium, muted, m = Modifier.padding(start = 4.dp))

@Composable internal fun Notifications() {
    T("Notificações: recolhida à esquerda, aberta à direita", 22, FontWeight.Bold)
    T("Simulação. Obras e capas inventadas. Quem desenha de verdade é o Android de cada celular, então cores e cantos mudam.", 13, color = muted, lines = 2)

    Head("1", "Capítulos novos de uma obra", "A capa aparece já recolhida. Tocar abre o primeiro capítulo novo.")
    Pair2({ Closed(works[0].title, "3 capítulos novos: 41 a 43", art = 0) }) {
        Cap("A. Recomendada: diz o que saiu")
        Open(works[0].title, art = 0, actions = listOf("Baixar", "Marcar como lidos", "Ver obra")) { Lines("41" to "A maré sobe duas vezes", "42" to "Óleo de lampião", "43" to "Quem apagou a luz?") }
        Cap("B. Alternativa: imagem grande")
        Open(works[0].title, actions = listOf("Baixar", "Marcar como lidos", "Ver obra"), big = {
            Box(Modifier.padding(start = 54.dp, end = 16.dp, top = 10.dp).fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp))) {
                Art(0, Modifier.matchParentSize().blur(14.dp)); Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .25f)))
                Art(0, Modifier.align(Alignment.Center).height(134.dp).width(92.dp).clip(RoundedCornerShape(10.dp)))
            }
        }) { T("3 capítulos novos: 41 a 43", 13, color = muted) }
    }

    Head("2", "Capítulos novos de várias obras", "Um grupo só, um aviso só. Cada obra abre sozinha e tem os mesmos botões.")
    Pair2({
        Closed("4 obras com capítulos novos", "", count = 4) { Lines(works[1].title to "capítulo 12", works[2].title to "capítulos 7 e 8") }
    }) {
        Column(Modifier.width(W).clip(cardShape).background(notifBg).padding(vertical = 12.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { Logo(); Spacer(Modifier.width(14.dp)); T("Tachi  •  4 obras com capítulos novos", 12, color = muted, m = Modifier.weight(1f)); Chevron(true) }
            listOf(1 to "Capítulo 12: Sopa de domingo", 2 to "Capítulos 7 e 8", 4 to "Capítulo 30", 6 to "5 capítulos novos: 18 a 22").forEach { (i, t) ->
                Row(Modifier.padding(start = 54.dp, end = 16.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T(works[i].title, weight = FontWeight.Medium); T(t, 13, color = muted) }; Large(i, s = 40.dp); Spacer(Modifier.width(12.dp)); Chevron(false) }
            }
        }
    }

    Head("3", "Downloads", "Mostra a fila inteira, não só o capítulo da vez. Um pedaço da barra por capítulo.")
    Pair2({
        Cap("Android 16+, ao vivo: fica na barra de status")
        StatusChip("3/8")
        Cap("Até o Android 15")
        Closed("Baixando 3 de 8", "${works[2].title}, capítulo 9", art = 2, bar = .32f)
    }) {
        Cap("Android 16+, ao vivo: sempre aberta, no topo")
        Open("Baixando 3 de 8 capítulos", sub = "Página 12 de 24", art = 2, actions = listOf("Pausar", "Cancelar"), pill = true, live = true) { T("${works[2].title}, capítulo 9", 13, color = muted); Segments(8, 2.5f) }
        Cap("Até o Android 15")
        Open("Baixando 3 de 8 capítulos", sub = "Página 12 de 24", art = 2, actions = listOf("Pausar", "Cancelar")) { T("${works[2].title}, capítulo 9", 13, color = muted); Spacer(Modifier.height(10.dp)); Bar(.32f) }
    }

    Head("4", "Downloads pausados, com erro ou prontos", "Pausado e erro dizem o motivo e já trazem o botão que resolve.")
    Pair2({
        Closed("Downloads pausados", "5 capítulos esperando Wi-Fi", icon = "pause")
        Closed("2 capítulos não baixaram", "${works[3].title} e ${works[7].title}", art = 3)
        Closed("8 capítulos prontos para ler", "${works[2].title} e mais 2 obras", art = 2, hasChevron = false)
    }) {
        Open("Downloads pausados", sub = "Downloads", icon = "pause", actions = listOf("Baixar sem Wi-Fi", "Cancelar todos")) { T("5 capítulos esperando Wi-Fi", 13, color = muted) }
        Open("2 capítulos não baixaram", sub = "Downloads", art = 3, actions = listOf("Tentar de novo", "Ver fila")) { Lines(works[3].title to "capítulo 5"); T("A fonte não respondeu", 13, color = muted); Lines(works[7].title to "capítulo 2"); T("Página 14 não existe mais", 13, color = muted) }
    }

    Head("5", "Atualização da biblioteca", "Ao vivo só quando você puxa para atualizar. A automática continua discreta.")
    Pair2({
        StatusChip("62%", "refresh")
        Cap("Automática, ou até o Android 15")
        Closed("Atualizando a biblioteca", "74 de 120 obras", bar = .62f)
    }) {
        Open("Atualizando a biblioteca", sub = "Biblioteca", actions = listOf("Cancelar"), pill = true, live = true) { T("74 de 120 obras, 9 com capítulos novos", 13, color = muted); Segments(1, .62f, "refresh"); }
    }

    Head("6", "Erros da biblioteca", "Hoje o toque abre um arquivo de texto. Passa a agrupar por motivo e a abrir uma tela do app.")
    Pair2({ Closed("4 obras não atualizaram", "Fonte fora do ar, e mais 1 motivo", icon = "info_outline") }) {
        Open("4 obras não atualizaram", sub = "Biblioteca", icon = "info_outline", actions = listOf("Tentar de novo", "Ver erros")) { Lines("3" to "A fonte Ilha Scans está fora do ar", "1" to "Precisa abrir no WebView") }
    }

    Head("7", "Versão nova do app", "As novidades aparecem antes de baixar, e a mesma notificação segue até instalar.")
    Pair2({
        Closed("Tachi 2.4 disponível", "Widgets novos e downloads ao vivo")
        Closed("Baixando o Tachi 2.4", "18 de 41 MB", bar = .44f)
        Closed("Tachi 2.4 pronto para instalar", "Toque para instalar", hasChevron = false)
    }) {
        Open("Tachi 2.4 disponível", sub = "Atualizações do app", actions = listOf("Baixar", "Ver tudo", "Pular esta")) { T("Widgets novos e downloads ao vivo", 13, color = muted); T("Editar categorias abre no começo da lista", 13, color = muted); T("Mais 6 novidades", 13, color = muted) }
    }

    Head("8", "Extensões", "Nome e versão de cada uma. Com uma só, o ícone dela.")
    Pair2({
        Closed("3 extensões para atualizar", "Ilha Scans, Ancoradouro e Farol Comics", icon = "extensions_outline")
        Closed("Falta você confirmar", "Toque para instalar a Ilha Scans", icon = "extensions_outline", hasChevron = false)
    }) {
        Open("3 extensões para atualizar", sub = "Extensões", icon = "extensions_outline", actions = listOf("Atualizar todas")) { Lines("Ilha Scans" to "1.4.8 para 1.4.12", "Ancoradouro" to "1.2.0 para 1.2.3", "Farol Comics" to "1.4.1 para 1.4.2") }
    }

    Head("9", "Backup e restauração", "O fim da restauração diz o que voltou e o que ficou de fora.")
    Pair2({
        Closed("Restaurando o backup", "212 de 340 obras", bar = .62f)
        Closed("Backup criado", "Hoje às 14:52", icon = "backup_restore")
    }) {
        Open("Backup restaurado", sub = "Backup", icon = "backup_restore", actions = listOf("Ver o que faltou")) { Lines("337" to "obras, 12 categorias"); Lines("3" to "obras sem a extensão instalada") }
    }

    Head("10", "Modo anônimo", "Fica igual, com o botão de desligar. Também ganha um botão rápido (ver outros).")
    Pair2({ Closed("Modo anônimo ligado", "O que você lê não entra no histórico", icon = "ui_incognito") }) {
        Open("Modo anônimo ligado", icon = "ui_incognito", actions = listOf("Desligar")) { T("O que você lê não entra no histórico", 13, color = muted) }
    }
}
