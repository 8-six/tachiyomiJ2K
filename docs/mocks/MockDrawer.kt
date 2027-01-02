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



internal enum class Down(val line: String, val note: String, val progress: Float?, val icon: String, val bad: Boolean = false) {
    RUN("Receitas de Dona Turmalina, cap. 12", "3 de 8", .62f, "pause"),
    PAUSED("Downloads pausados", "faltam 6", .3f, "play"),
    WIFI("Esperando o Wi-Fi", "faltam 6", .3f, "wifi"),
    FAILED("2 capítulos com erro", "7 prontos", 1f, "refresh", true),
    DONE("8 capítulos prontos para ler", "", null, "close"),
    ONE("Receitas de Dona Turmalina, cap. 12", "1 de 1", .62f, "pause"),
    NONE("", "", null, ""),
}

@Composable internal fun Handle() = Box(Modifier.fillMaxWidth().padding(top = 8.dp), Alignment.Center) { Box(Modifier.size(32.dp, 4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(.4f))) }

/** The first step: one line, its bar and the one action that fits. */
@Composable internal fun Peek(d: Down) = Column {
    Handle()
    if (d == Down.NONE) { Spacer(Modifier.height(10.dp)); return@Column }
    val tone = if (d.bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(Modifier.padding(start = TachiTokens.ListHorizontalMargin, end = 4.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (d == Down.DONE) { Icon(Icons.Filled.CheckCircle, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(10.dp)) }
        Text(d.line, style = MaterialTheme.typography.bodyMedium, color = tone, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Text(d.note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (d == Down.DONE) TachiTextButton(onClick = {}) { Text("Ver") }
        if (d == Down.WIFI) Hint("wifi") else Act(d.icon)
    }
    if (d.progress != null) LinearProgressIndicator({ d.progress }, Modifier.fillMaxWidth(), color = if (d.bad) MaterialTheme.colorScheme.error else ProgressIndicatorDefaults.linearColor, drawStopIndicator = {})
    else Spacer(Modifier.height(4.dp))
}

@Composable internal fun QueueRow(i: Int, title: String, note: String, bad: Boolean = false, end: @Composable RowScope.() -> Unit = { Act("close") }) =
    TachiCompactRow(title = title, summary = note, icon = { Art(i, Modifier.size(28.dp, 40.dp).clip(MaterialTheme.shapes.small)) }, iconEdge = TachiTokens.ListHorizontalMargin, isProblem = bad, trailing = end)

/** Two opposite choices in one pill, as J2K draws them. */
@Composable internal fun Pair2(a: String, b: String, on: Int = -1) = Row(
    Modifier.height(36.dp).clip(CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape), verticalAlignment = Alignment.CenterVertically,
) {
    listOf(a, b).forEachIndexed { i, t ->
        if (i == 1) Box(Modifier.width(1.dp).height(18.dp).background(MaterialTheme.colorScheme.outline))
        Box(Modifier.fillMaxHeight().background(if (on == i) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent).padding(horizontal = 14.dp), Alignment.Center) {
            Text(t, style = MaterialTheme.typography.labelLarge, color = if (on == i) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable internal fun FilterRow(vararg pairs: Triple<String, String, Int>) = Row(Modifier.padding(vertical = 4.dp).horizontalScroll(rememberScrollState()).padding(horizontal = TachiTokens.CardMargin), horizontalArrangement = Arrangement.spacedBy(8.dp)) { pairs.forEach { Pair2(it.first, it.second, it.third) } }

/** What a whole-library drawer holds under its first step. */
@Composable internal fun LibraryTools(on: Boolean) = Column(Modifier.padding(bottom = 8.dp)) {
    TachiSectionTitle(title = "Filtros", action = { if (on) TachiTextButton(onClick = {}, modifier = Modifier.padding(end = 8.dp)) { Text("Limpar") } })
    FilterRow(Triple("Não iniciados", "Em progresso", -1), Triple("Não lidos", "Lidos", if (on) 0 else -1), Triple("Marcadores", "Sem marcadores", -1))
    FilterRow(Triple("Baixados", "Não baixados", if (on) 0 else -1), Triple("Em andamento", "Concluídos", -1), Triple("Rastreados", "Não rastreados", -1))
    Spacer(Modifier.height(10.dp))
    ConnectedActions(listOf(ConnectedAction(pt("group_by"), "Agrupar por") {}, ConnectedAction(pt("unfold_less_horizontal"), "Fechar tudo") {}, ConnectedAction(pt("tune"), "Exibição") {}), Modifier.padding(horizontal = TachiTokens.CardMargin), MaterialTheme.colorScheme.surfaceContainerHighest)
}
@Composable internal fun Queue(d: Down) = Column {
    if (d == Down.FAILED) {
        QueueRow(3, "Robô de quintal, cap. 7", "O site não respondeu", true) { Act("refresh") }
        QueueRow(5, "O trem que dorme, cap. 31", "Sem espaço no aparelho", true) { Act("refresh") }
    } else {
        QueueRow(1, "Receitas de Dona Turmalina, cap. 13", "A seguir")
        QueueRow(2, "Cartógrafa do vento sul, cap. 88", "Depois")
    }
    Row(Modifier.padding(horizontal = TachiTokens.CardMargin, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (d == Down.FAILED) Btn("Tentar todos", "refresh", Modifier.weight(1f))
        Btn(if (d == Down.FAILED) "Abrir a fila" else "Abrir a fila, 8 capítulos", "download", Modifier.weight(1f))
    }
    TachiDivider()
}

/** The drawer over the navigation bar; [open] is how far it is pulled. What is pulled up shows under the first step, which never changes place. */
@Composable internal fun Drawer(open: Float, first: @Composable () -> Unit, rest: (@Composable () -> Unit)?) = Surface(
    color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = androidx.compose.foundation.shape.CornerSize(0), bottomEnd = androidx.compose.foundation.shape.CornerSize(0)), shadowElevation = 6.dp,
) {
    Column(Modifier.fillMaxWidth()) {
        first()
        if (rest != null) androidx.compose.ui.layout.Layout(content = rest, modifier = Modifier.clipToBounds()) { ms, c ->
            val p = ms.map { it.measure(c.copy(minHeight = 0)) }; val h = p.sumOf { it.height }
            layout(c.maxWidth, (h * open).toInt()) { var y = 0; p.forEach { it.place(0, y); y += it.height } }
        }
    }
}
