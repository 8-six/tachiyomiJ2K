@file:Suppress("ALL")

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import java.io.File

internal val repoDir = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
/** Where docs/mocks/render.sh looks for the picture of [name]. */
internal fun mockFile(name: String) = File(repoDir, "build/mocks/$name.png").path
internal val vecs by lazy {
    repoDir.walkTopDown().onEnter { it.name !in setOf("build", ".git", ".gradle") }.filter { it.name.startsWith("ic_") && it.extension == "xml" }.associateBy { it.nameWithoutExtension }
}
internal val extra = mapOf(
    "dns" to "M20,13H4c-0.55,0 -1,0.45 -1,1v6c0,0.55 0.45,1 1,1h16c0.55,0 1,-0.45 1,-1v-6c0,-0.55 -0.45,-1 -1,-1zM7,19c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2 2,0.9 2,2 -0.9,2 -2,2zM20,3H4c-0.55,0 -1,0.45 -1,1v6c0,0.55 0.45,1 1,1h16c0.55,0 1,-0.45 1,-1V4c0,-0.55 -0.45,-1 -1,-1zM7,9c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2 2,0.9 2,2 -0.9,2 -2,2z",
    "widgets" to "M13,13v8h8v-8h-8zM3,21h8v-8H3v8zM3,3v8h8V3H3zM16.66,1.69L11,7.34 16.66,13l5.66,-5.66 -5.66,-5.65z",
    "bolt" to "M11,21h-1l1,-7H7.5c-0.58,0 -0.57,-0.32 -0.38,-0.66 0.19,-0.34 0.05,-0.08 0.07,-0.12C8.48,10.94 10.42,7.54 13,3h1l-1,7h3.5c0.49,0 0.56,0.33 0.47,0.51l-0.07,0.15C12.96,17.55 11,21 11,21z",
    "wifi" to "M1,9l2,2c4.97,-4.97 13.03,-4.97 18,0l2,-2C16.93,2.93 7.08,2.93 1,9zM9,17l3,3 3,-3c-1.65,-1.66 -4.34,-1.66 -6,0zM5,13l2,2c2.76,-2.76 7.24,-2.76 10,0l2,-2C15.14,9.14 8.87,9.14 5,13z",
    "moon" to "M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9 9,-4.03 9,-9c0,-0.46 -0.04,-0.92 -0.1,-1.36 -0.98,1.37 -2.58,2.26 -4.4,2.26 -2.98,0 -5.4,-2.42 -5.4,-5.4 0,-1.81 0.89,-3.42 2.26,-4.4C12.92,3.04 12.46,3 12,3z",
    "play" to "M8,5v14l11,-7z",
    "torch" to "M6,14l3,3v5h6v-5l3,-3V9H6V14zM11,2h2v3h-2V2zM3.5,5.88l1.41,-1.41l2.12,2.12L5.62,8L3.5,5.88zM16.96,6.59l2.12,-2.12l1.41,1.41L18.38,8L16.96,6.59z",
    "bt" to "M17.71,7.71L12,2h-1v7.59L6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 11,14.41V22h1l5.71,-5.71 -4.3,-4.29 4.3,-4.29zM13,5.83l1.88,1.88L13,9.59V5.83zM14.88,16.29L13,18.17v-3.76l1.88,1.88z",
    "bell" to "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z",
    "down" to "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6 -6,-6 1.41,-1.41z",
    "up" to "M7.41,15.41L12,10.83l4.59,4.58L18,14l-6,-6 -6,6z",
    "dot" to "M12,8a4,4 0 1,0 0.01,0z",
    "search" to "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3S3,5.91 3,9.5 5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14 9.5,14z",
    "lock" to "M18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10c0,-1.1 -0.9,-2 -2,-2zM9,6c0,-1.66 1.34,-3 3,-3s3,1.34 3,3v2H9V6z",
    "refresh" to "M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82,2.33 -3.04,4 -5.65,4 -3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z",
)
private val cache = mutableMapOf<String, ImageVector>()
internal fun vec(name: String): ImageVector = cache.getOrPut(name) {
    val isLogo = name == "logo"
    val paths: List<String>; val size: Float
    if (name in extra) { paths = listOf(extra.getValue(name)); size = 24f } else {
        val t = vecs.getValue(if (isLogo) "ic_tachi_monochrome_launcher" else "ic_${name}_24dp").readText()
        paths = Regex("pathData=\"([^\"]+)\"").findAll(t).map { it.groupValues[1] }.toList()
        size = Regex("viewportWidth=\"([0-9.]+)\"").find(t)!!.groupValues[1].toFloat()
    }
    val view = if (isLogo) 50f else size
    ImageVector.Builder(name, 24.dp, 24.dp, view, view).apply {
        if (isLogo) addGroup(translationX = -29f, translationY = -29f)
        paths.forEach { addPath(addPathNodes(it), fill = SolidColor(Color.Black)) }
        if (isLogo) clearGroup()
    }.build()
}

@Composable internal fun Ico(name: String, size: Dp = 20.dp, tint: Color = LocalContentColor.current, m: Modifier = Modifier) =
    Icon(vec(name), null, m.size(size), tint = tint)

@Composable internal fun T(text: String, size: Int = 14, weight: FontWeight = FontWeight.Normal, color: Color = LocalContentColor.current, lines: Int = 1, m: Modifier = Modifier) =
    Text(text, m, color = color, fontSize = size.sp, fontWeight = weight, maxLines = lines, overflow = TextOverflow.Ellipsis, lineHeight = (size * 1.38f).sp, letterSpacing = 0.sp)

internal val muted @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

internal data class Work(val title: String, val art: Int)
internal val works = listOf(
    Work("A faroleira de Marimbá", 0), Work("Receitas de Dona Turmalina", 1), Work("Cartógrafa do vento sul", 2), Work("Robô de quintal", 3),
    Work("Clube do meio-dia e meia", 4), Work("O trem que dorme", 5), Work("Abelhas de bolso", 6), Work("Vila das pipas", 7),
)

/** Invented covers: flat landscapes drawn by code. */
@Composable internal fun Art(i: Int, m: Modifier = Modifier, title: Boolean = false) {
    val p = listOf(
        listOf(0xFF1B2A5B, 0xFFF59E63, 0xFF0F1B3D, 0xFFFFE7B8), listOf(0xFFB23A48, 0xFFFCB9B2, 0xFF6A1B2A, 0xFFFFF1E0),
        listOf(0xFF0B6E6E, 0xFFA8E6CF, 0xFF064444, 0xFFFFF7D6), listOf(0xFF5B8C3A, 0xFFF4E285, 0xFF2F4F1E, 0xFFFF8F5A),
        listOf(0xFF6B3FA0, 0xFFF7A8C9, 0xFF3A1F63, 0xFFFFE08A), listOf(0xFF14213D, 0xFF5C7AEA, 0xFF0A1122, 0xFFFCA311),
        listOf(0xFFE0A100, 0xFFFFF0B3, 0xFF7A4B00, 0xFF3D2600), listOf(0xFF2A9DF4, 0xFFD6F0FF, 0xFF1B5E8C, 0xFFE63946),
    )[i % 8].map { Color(it) }
    Canvas(m.clipToBounds()) {
        val w = size.width; val h = size.height; val u = minOf(w, h)
        drawRect(Brush.verticalGradient(listOf(p[0], p[1])))
        drawCircle(p[3], u * .17f, Offset(w * .68f, h * .27f))
        fun hill(y: Float, a: Float, c: Color, s: Float) = drawPath(Path().apply {
            moveTo(0f, h); lineTo(0f, h * y); cubicTo(w * .3f, h * (y - a), w * (.45f + s), h * (y + a), w, h * (y - a * .4f)); lineTo(w, h); close()
        }, c)
        hill(.68f, .12f, lerp(p[0], p[2], .5f), .1f); hill(.82f, .07f, p[2], .2f)
        when (i % 8) {
            0 -> { drawPath(Path().apply { moveTo(w * .25f, h * .78f); lineTo(w * .29f, h * .42f); lineTo(w * .37f, h * .42f); lineTo(w * .41f, h * .78f); close() }, p[3]); drawRect(p[0], Offset(w * .285f, h * .36f), Size(w * .09f, h * .06f)); drawPath(Path().apply { moveTo(w * .36f, h * .39f); lineTo(w, h * .28f); lineTo(w, h * .5f); close() }, p[3].copy(alpha = .28f)) }
            1 -> { drawArc(p[3], 0f, 180f, true, Offset(w * .2f, h * .48f), Size(w * .6f, h * .34f)); repeat(3) { k -> drawCircle(p[3].copy(alpha = .5f), u * .045f, Offset(w * (.38f + .12f * k), h * (.55f - .07f * k))) } }
            2 -> repeat(4) { k -> drawLine(p[3].copy(alpha = .75f), Offset(w * (.05f + .12f * k), h * (.42f + .07f * k)), Offset(w * (.55f + .12f * k), h * (.36f + .07f * k)), u * .02f, StrokeCap.Round) }
            3 -> { drawRoundRect(p[3], Offset(w * .3f, h * .46f), Size(w * .4f, h * .24f), CornerRadius(u * .06f)); drawCircle(p[2], u * .045f, Offset(w * .42f, h * .56f)); drawCircle(p[2], u * .045f, Offset(w * .58f, h * .56f)); drawLine(p[2], Offset(w * .5f, h * .46f), Offset(w * .5f, h * .38f), u * .02f) }
            4 -> { drawCircle(p[3], u * .2f, Offset(w * .42f, h * .58f)); drawLine(p[2], Offset(w * .42f, h * .58f), Offset(w * .42f, h * .58f - u * .15f), u * .025f, StrokeCap.Round); drawLine(p[2], Offset(w * .42f, h * .58f), Offset(w * .42f, h * .58f + u * .11f), u * .025f, StrokeCap.Round) }
            5 -> { drawRoundRect(p[3], Offset(w * .1f, h * .62f), Size(w * .7f, h * .13f), CornerRadius(u * .05f)); repeat(4) { k -> drawRect(p[0], Offset(w * (.16f + .15f * k), h * .645f), Size(w * .09f, h * .045f)) } }
            6 -> repeat(7) { k -> val cx = w * (.24f + .2f * (k % 3) + if (k / 3 == 1) .1f else 0f); drawCircle(p[3].copy(alpha = .8f), u * .085f, Offset(cx, h * (.5f + .1f * (k / 3)))) }
            else -> { drawPath(Path().apply { moveTo(w * .35f, h * .3f); lineTo(w * .5f, h * .46f); lineTo(w * .35f, h * .62f); lineTo(w * .2f, h * .46f); close() }, p[3]); drawLine(p[3], Offset(w * .35f, h * .62f), Offset(w * .55f, h * .9f), u * .012f) }
        }
    }
}

@Composable internal fun Sheet(dark: Boolean, width: Dp, content: @Composable ColumnScope.() -> Unit) {
    TachiTheme(darkTheme = dark, dynamicColor = false) {
        MaterialTheme(typography = Typography()) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                Column(Modifier.wrapContentHeight(Alignment.Top, unbounded = true).width(width).testTag("sheet").background(if (dark) Color(0xFF101216) else Color(0xFFDDE2EC)).padding(24.dp), content = content)
            }
        }
    }
}
