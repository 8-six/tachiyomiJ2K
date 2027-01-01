// The kit always draws at the default density.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.core.ui.screenshots

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

internal const val DESIGN_KIT_TAG = "design_kit"

private val ColumnWidth = 400.dp
private val ColumnGap = 32.dp
private val SectionGap = 32.dp
private val SpecimenGap = 16.dp
private val PieceGap = 8.dp

/** What each overlay looks like, by its name. */
@Immutable
internal data class KitPictures(
    val byName: Map<String, ImageBitmap>,
)

/**
 * Every value of the theme and every component of `:core:ui`, each under its own name. A dialog, a sheet or a menu
 * opens in a window of its own, so it comes in [overlays] as a picture taken before.
 */
@Composable
internal fun DesignKit(overlays: KitPictures) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            modifier = Modifier.testTag(DESIGN_KIT_TAG).padding(ColumnGap),
            horizontalArrangement = Arrangement.spacedBy(ColumnGap),
        ) {
            KitColumn {
                ColorSection()
                ThemeSection()
                PaperSection()
                OverlaySection(
                    title = "Pickers, menus and tips",
                    overlays = overlays,
                    isDialog = false,
                )
            }

            KitColumn {
                TypeSection()
                ShapeSection()
                SpacingSection()
                IconSection()
            }

            KitColumn {
                ButtonSection()
                ChipSection()
                ControlSection()
                ProgressSection()
                CoverSection()
            }

            KitColumn {
                RowSection()
                SettingsSection()
                CardSection()
                StateSection()
            }

            KitColumn {
                SelectionSection()
                BarSection()
                FieldSection()
                TabSection()
            }

            KitColumn {
                OverlaySection(title = "Dialogs and sheets", overlays = overlays, isDialog = true)
            }
        }
    }
}

@Composable
private fun OverlaySection(
    title: String,
    overlays: KitPictures,
    isDialog: Boolean,
) {
    KitSection(title) {
        overlays.byName.forEach { (name, picture) ->
            val isShown = if (isDialog) name in kitDialogs else name !in kitDialogs

            if (isShown) Specimen(name) { Image(bitmap = picture, contentDescription = null) }
        }
    }
}

@Composable
private fun KitColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.width(ColumnWidth),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
        content = content,
    )
}

@Composable
internal fun KitSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SpecimenGap)) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        content()
    }
}

/** What [name] looks like, with the name over it. */
@Composable
internal fun Specimen(
    name: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PieceGap)) {
        KitCaption(name)
        content()
    }
}

/** A [Specimen] of small pieces side by side. */
@Composable
internal fun SpecimenRow(
    name: String,
    content: @Composable FlowRowScope.() -> Unit,
) {
    Specimen(name) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(PieceGap),
            verticalArrangement = Arrangement.spacedBy(PieceGap),
            itemVerticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
internal fun KitCaption(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
    )
}
