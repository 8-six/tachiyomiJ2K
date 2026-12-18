package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** J2K's chart colors: the pie palette, the status and score maps and the rank badge, as Compose tokens. */
object StatsChartColors {
    private const val UNKNOWN_STATUS = 0
    private const val INNER_RING_WHITE = 0.35f

    val pie: List<Color> =
        listOf(
            Color(0xFF55E2CF),
            Color(0xFF57AEE2),
            Color(0xFF5668E2),
            Color(0xFF8A56E2),
            Color(0xFFCE56E2),
            Color(0xFFE256AE),
            Color(0xFFE25768),
            Color(0xFFE28956),
            Color(0xFFE3CF56),
            Color(0xFFAEE256),
            Color(0xFF68E257),
            Color(0xFF56E28A),
        )

    private val statusColors: Map<Int, Color> =
        mapOf(
            UNKNOWN_STATUS to Color(0xFF5B5B5B),
            1 to Color(0xFF3BAEEA),
            2 to Color(0xFF7BD555),
            3 to Color(0xFFF79A63),
            4 to Color(0xFFD29D2F),
            5 to Color(0xFFE85D75),
            6 to Color(0xFFF17575),
        )

    val scores: List<Color> =
        listOf(
            Color(0xFFD2492D),
            Color(0xFFD2642C),
            Color(0xFFD2802E),
            Color(0xFFD29D2F),
            Color(0xFFD2B72E),
            Color(0xFFD3D22E),
            Color(0xFFB8D22C),
            Color(0xFF9CD42E),
            Color(0xFF81D12D),
            Color(0xFF63D42E),
        )

    val rankBadge: Color = Color(0xFFE5C07B)
    val onRankBadge: Color = Color(0xFF000000)

    fun status(code: Int): Color = statusColors[code] ?: statusColors.getValue(UNKNOWN_STATUS)

    fun score(score: Int): Color = scores[(score - 1).coerceIn(minimumValue = 0, maximumValue = scores.lastIndex)]

    /** The thin pale ring just inside J2K's pie hole: the slice color mixed toward white. */
    fun pieInnerRing(slice: Color): Color = lerp(start = slice, stop = Color.White, fraction = INNER_RING_WHITE)
}
