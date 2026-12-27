// The kit always draws at the default density.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.core.ui.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.designsystem.theme.StatsChartColors
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.designsystem.theme.family
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR
import eu.kanade.tachiyomi.core.ui.R as UiR

private val RoleWidth = 128.dp
private val RoleHeight = 44.dp
private val PieceSize = 72.dp
private val ChartColorSize = 24.dp
private val BarHeight = 12.dp
private val IconColumn = 196.dp
private val TextEdge = 6.dp
private const val ICON_PREFIX = "ic_"

@Composable
internal fun ColorSection() {
    KitSection("Colors") {
        colorRoles(MaterialTheme.colorScheme).forEach { (group, roles) ->
            SpecimenRow(group) {
                roles.forEach { role -> ColorRole(role) }
            }
        }

        SpecimenRow("StatsChartColors.pie") { StatsChartColors.pie.forEach { ColorSquare(it) } }
        SpecimenRow("StatsChartColors.scores") { StatsChartColors.scores.forEach { ColorSquare(it) } }
    }
}

@Composable
internal fun ThemeSection() {
    val appearance = LocalTachiAppearance.current

    KitSection("Themes") {
        Themes.entries.forEach { theme ->
            Specimen("${theme.name} · ${stringResource(theme.nameRes)} / ${stringResource(theme.darkNameRes)}") {
                TachiTheme(
                    dynamicColor = false,
                    theme = theme,
                    nightMode = if (appearance.isDark) ThemeNightMode.DARK else ThemeNightMode.LIGHT,
                ) {
                    ThemeStrip(MaterialTheme.colorScheme)
                }
            }
        }
    }
}

@Composable
internal fun PaperSection() {
    KitSection("Novel papers") {
        SpecimenRow("NovelPapers") {
            listOf(
                "Light" to NovelPapers.Light,
                "Sepia" to NovelPapers.Sepia,
                "Dark" to NovelPapers.Dark,
                "Black" to NovelPapers.Black,
            ).forEach { (name, paper) ->
                ColorRole(ColorRoleSample(name = name, color = paper.background, onColor = paper.text))
            }
        }
    }
}

@Composable
internal fun TypeSection() {
    KitSection("Text styles") {
        Column {
            textStyles(MaterialTheme.typography).forEach { (name, style) ->
                Row {
                    Text(
                        text = name,
                        maxLines = 1,
                        style = style,
                        modifier = Modifier.weight(1f).alignByBaseline(),
                    )
                    Box(modifier = Modifier.alignByBaseline()) {
                        KitCaption("${style.fontSize.value.toInt()}/${style.lineHeight.value.toInt()}")
                    }
                }
            }
        }

        Specimen("ThemeFont") {
            ThemeFont.entries.forEach { font ->
                Text(
                    text = "${font.name} · The quick brown fox",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = font.family()),
                )
            }
        }
    }
}

@Composable
internal fun ShapeSection() {
    val color = MaterialTheme.colorScheme.primary

    KitSection("Corners") {
        ThemeCorners.entries.forEach { corners ->
            SpecimenRow("ThemeCorners.${corners.name}: extraSmall, small, medium, large, extraLarge") {
                TachiTheme(dynamicColor = false, corners = corners) {
                    ShapePieces(shapes = MaterialTheme.shapes, color = color)
                }
            }
        }
    }
}

@Composable
internal fun SpacingSection() {
    KitSection("Spaces and sizes") {
        ThemeDensity.entries.forEach { density ->
            Specimen("ThemeDensity.${density.name}") {
                spaces(TachiSpacing.forDensity(density)).forEach { (name, size) -> SpaceBar(name, size) }
            }
        }

        Specimen("TachiTokens") {
            SpaceBar("ListHorizontalMargin", TachiTokens.ListHorizontalMargin)
            SpaceBar("CardMargin", TachiTokens.CardMargin)
            SpaceBar("CardTextMargin", TachiTokens.CardTextMargin)
            SpaceBar("GridGap", TachiTokens.GridGap)
            SpaceBar("Icon", TachiTokens.Icon)
            SpaceBar("TouchTarget", TachiTokens.TouchTarget)
        }
    }
}

@Composable
internal fun IconSection() {
    KitSection("Icons") {
        SpecimenRow(":core:ui and :core:designsystem") {
            (icons(UiR.drawable::class.java) + icons(DesignSystemR.drawable::class.java)).forEach { (name, id) ->
                Row(modifier = Modifier.width(IconColumn), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id),
                        contentDescription = null,
                        modifier = Modifier.padding(end = TextEdge).size(TachiTokens.Icon),
                    )
                    KitCaption(name)
                }
            }
        }
    }
}

private data class ColorRoleSample(
    val name: String,
    val color: Color,
    val onColor: Color,
)

@Composable
private fun ColorRole(role: ColorRoleSample) {
    Box(
        modifier =
            Modifier
                .size(width = RoleWidth, height = RoleHeight)
                .background(color = role.color, shape = MaterialTheme.shapes.small)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = MaterialTheme.shapes.small,
                ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = role.name,
            color = role.onColor,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = TextEdge),
        )
    }
}

@Composable
private fun ColorSquare(color: Color) {
    Box(modifier = Modifier.size(ChartColorSize).background(color = color, shape = MaterialTheme.shapes.extraSmall))
}

@Composable
private fun ThemeStrip(scheme: ColorScheme) {
    val colors =
        listOf(
            scheme.primary,
            scheme.primaryContainer,
            scheme.secondary,
            scheme.secondaryContainer,
            scheme.tertiary,
            scheme.background,
            scheme.surfaceContainerHigh,
            scheme.onSurface,
        )

    Row(modifier = Modifier.fillMaxWidth().border(width = 1.dp, color = scheme.outlineVariant)) {
        colors.forEach { color -> Box(modifier = Modifier.weight(1f).height(ChartColorSize).background(color)) }
    }
}

@Composable
private fun ShapePieces(
    shapes: Shapes,
    color: Color,
) {
    Row {
        listOf(shapes.extraSmall, shapes.small, shapes.medium, shapes.large, shapes.extraLarge).forEach { shape ->
            Box(
                modifier =
                    Modifier
                        .padding(end = TextEdge)
                        .size(PieceSize)
                        .background(color = color, shape = shape),
            )
        }
    }
}

@Composable
private fun SpaceBar(
    name: String,
    size: Dp,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(IconColumn)) { KitCaption("$name ${size.value}") }
        Box(modifier = Modifier.size(width = size, height = BarHeight).background(MaterialTheme.colorScheme.primary))
    }
}

private fun icons(drawables: Class<*>): List<Pair<String, Int>> =
    drawables.fields
        .asSequence()
        .filter { field -> field.name.startsWith(ICON_PREFIX) }
        .map { field -> field.name to field.getInt(null) }
        .sortedBy { (name, _) -> name }
        .toList()

private fun spaces(spacing: TachiSpacing): List<Pair<String, Dp>> =
    listOf(
        "extraSmall" to spacing.extraSmall,
        "small, gridGap" to spacing.small,
        "itemVertical" to spacing.itemVertical,
        "rowVertical" to spacing.rowVertical,
        "medium" to spacing.medium,
        "large" to spacing.large,
        "control" to spacing.control,
        "rowHeight" to spacing.rowHeight,
    )

private fun textStyles(typography: Typography) =
    listOf(
        "displayLarge" to typography.displayLarge,
        "displayMedium" to typography.displayMedium,
        "displaySmall" to typography.displaySmall,
        "headlineLarge" to typography.headlineLarge,
        "headlineMedium" to typography.headlineMedium,
        "headlineSmall" to typography.headlineSmall,
        "titleLarge" to typography.titleLarge,
        "titleMedium" to typography.titleMedium,
        "titleSmall" to typography.titleSmall,
        "bodyLarge" to typography.bodyLarge,
        "bodyMedium" to typography.bodyMedium,
        "bodySmall" to typography.bodySmall,
        "labelLarge" to typography.labelLarge,
        "labelMedium" to typography.labelMedium,
        "labelSmall" to typography.labelSmall,
    )

private fun colorRoles(scheme: ColorScheme): List<Pair<String, List<ColorRoleSample>>> =
    listOf(
        "Accents" to accentRoles(scheme),
        "Surfaces" to surfaceRoles(scheme),
        "Lines and overlays" to
            listOf(
                ColorRoleSample(name = "outline", color = scheme.outline, onColor = scheme.surface),
                ColorRoleSample(name = "outlineVariant", color = scheme.outlineVariant, onColor = scheme.onSurface),
                ColorRoleSample(name = "scrim", color = scheme.scrim, onColor = Color.White),
            ),
    )

private fun accentRoles(scheme: ColorScheme) =
    listOf(
        ColorRoleSample(name = "primary", color = scheme.primary, onColor = scheme.onPrimary),
        ColorRoleSample(
            name = "primaryContainer",
            color = scheme.primaryContainer,
            onColor = scheme.onPrimaryContainer,
        ),
        ColorRoleSample(name = "inversePrimary", color = scheme.inversePrimary, onColor = scheme.inverseSurface),
        ColorRoleSample(name = "secondary", color = scheme.secondary, onColor = scheme.onSecondary),
        ColorRoleSample(
            name = "secondaryContainer",
            color = scheme.secondaryContainer,
            onColor = scheme.onSecondaryContainer,
        ),
        ColorRoleSample(name = "tertiary", color = scheme.tertiary, onColor = scheme.onTertiary),
        ColorRoleSample(
            name = "tertiaryContainer",
            color = scheme.tertiaryContainer,
            onColor = scheme.onTertiaryContainer,
        ),
        ColorRoleSample(name = "error", color = scheme.error, onColor = scheme.onError),
        ColorRoleSample(name = "errorContainer", color = scheme.errorContainer, onColor = scheme.onErrorContainer),
    )

private fun surfaceRoles(scheme: ColorScheme) =
    listOf(
        ColorRoleSample(name = "background", color = scheme.background, onColor = scheme.onBackground),
        ColorRoleSample(name = "surface", color = scheme.surface, onColor = scheme.onSurface),
        ColorRoleSample(name = "onSurfaceVariant", color = scheme.surface, onColor = scheme.onSurfaceVariant),
        ColorRoleSample(name = "surfaceDim", color = scheme.surfaceDim, onColor = scheme.onSurface),
        ColorRoleSample(name = "surfaceBright", color = scheme.surfaceBright, onColor = scheme.onSurface),
        ColorRoleSample(name = "surfaceVariant", color = scheme.surfaceVariant, onColor = scheme.onSurfaceVariant),
        ColorRoleSample(name = "containerLowest", color = scheme.surfaceContainerLowest, onColor = scheme.onSurface),
        ColorRoleSample(name = "containerLow", color = scheme.surfaceContainerLow, onColor = scheme.onSurface),
        ColorRoleSample(name = "container", color = scheme.surfaceContainer, onColor = scheme.onSurface),
        ColorRoleSample(name = "containerHigh", color = scheme.surfaceContainerHigh, onColor = scheme.onSurface),
        ColorRoleSample(name = "containerHighest", color = scheme.surfaceContainerHighest, onColor = scheme.onSurface),
        ColorRoleSample(name = "inverseSurface", color = scheme.inverseSurface, onColor = scheme.inverseOnSurface),
    )
