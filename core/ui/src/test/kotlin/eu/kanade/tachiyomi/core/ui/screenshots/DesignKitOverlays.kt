// The kit always draws at the default density.
@file:Suppress("ktlint:tachi:fixed-gap")
@file:OptIn(ExperimentalMaterial3Api::class)

package eu.kanade.tachiyomi.core.ui.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPaper
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.ui.components.CategoryPick
import eu.kanade.tachiyomi.core.ui.components.NovelColorDialog
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCategorySheet
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceDialog
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceSheet
import eu.kanade.tachiyomi.core.ui.components.TachiDatePickerDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuCheck
import eu.kanade.tachiyomi.core.ui.components.TachiMenuChoice
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuLabel
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPageItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiSwitchRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton

private val SheetEdge = 16.dp

// The date picker needs the tall one. The short one leaves less of the empty screen over a sheet.
private const val TALL_SCREEN = 620
private const val SHORT_SCREEN = 380

// 2026-01-15, so the calendar never moves.
private const val SAMPLE_DAY = 1_768_435_200_000L

/** Something that opens in a window of its own. */
internal data class KitOverlay(
    val name: String,
    val screenHeight: Int = TALL_SCREEN,
    val content: @Composable () -> Unit,
)

/** The overlays that share a column. The others stand under the colors. */
internal val kitDialogs =
    setOf("TachiAlertDialog", "TachiChoiceDialog", "TachiChoiceSheet", "TachiModalBottomSheet", "NovelColorDialog")

internal val kitOverlays: List<KitOverlay> =
    listOf(
        KitOverlay("TachiAlertDialog") {
            TachiAlertDialog(
                onDismissRequest = {},
                title = { Text("Delete downloads?") },
                text = { Text("The chapters leave this device.") },
                confirmButton = { TachiDestructiveButton(onClick = {}) { Text("Delete") } },
                dismissButton = { TachiTextButton(onClick = {}) { Text("Cancel") } },
            )
        },
        KitOverlay("TachiChoiceDialog") {
            TachiChoiceDialog(
                title = "Sort by",
                options = listOf("Title", "Last read", "Date added"),
                selected = 1,
                onSelect = {},
                onDismiss = {},
            )
        },
        KitOverlay("TachiChoiceSheet") {
            TachiChoiceSheet(
                title = "Automatic updates",
                options = listOf("Never", "Every 12 hours", "Daily"),
                selected = 2,
                onSelect = {},
                onDismiss = {},
            )
        },
        KitOverlay(name = "TachiCategorySheet", screenHeight = SHORT_SCREEN) {
            TachiCategorySheet(
                picks =
                    listOf(
                        CategoryPick(name = "Reading", state = ToggleableState.On, count = 62),
                        CategoryPick(name = "Later", state = ToggleableState.Indeterminate, count = 14),
                    ),
                onConfirm = {},
                onDismiss = {},
            )
        },
        KitOverlay(name = "TachiModalBottomSheet", screenHeight = SHORT_SCREEN) {
            TachiModalBottomSheet(onDismissRequest = {}) {
                TachiSheetHeader(title = "Display")
                TachiSwitchRow(isChecked = true, onCheckedChange = {}, edge = SheetEdge) {
                    Text(text = "Unread badge", modifier = Modifier.weight(1f))
                }

                TachiSwitchRow(isChecked = false, onCheckedChange = {}, edge = SheetEdge) {
                    Text(text = "Language badge", modifier = Modifier.weight(1f))
                }
            }
        },
        KitOverlay("NovelColorDialog") {
            NovelColorDialog(
                title = "Background",
                color = NovelPapers.Sepia.background,
                swatches = NovelPapers.CustomBackgrounds,
                paper = { color ->
                    NovelPaper(background = color ?: NovelPapers.Light.background, text = NovelPapers.Sepia.text)
                },
                onPick = {},
                onDismiss = {},
            )
        },
        KitOverlay("TachiDatePickerDialog") {
            TachiDatePickerDialog(
                onDismissRequest = {},
                confirmButton = { TachiTextButton(onClick = {}) { Text("OK") } },
                dismissButton = { TachiTextButton(onClick = {}) { Text("Cancel") } },
            ) {
                DatePicker(state = rememberDatePickerState(initialSelectedDateMillis = SAMPLE_DAY))
            }
        },
        KitOverlay("TachiDropdownMenu with TachiMenuItem") {
            Box {
                TachiDropdownMenu(expanded = true, onDismissRequest = {}) {
                    TachiMenuItem(text = { Text("Download") }, onClick = {})
                    TachiMenuItem(text = { Text("Mark as read") }, onClick = {})
                    TachiMenuItem(text = { Text("Unavailable") }, onClick = {}, enabled = false)
                }
            }
        },
        KitOverlay("TachiMenuPages with TachiMenuTitle") {
            Box {
                TachiDropdownMenu(expanded = true, onDismissRequest = {}) {
                    TachiMenuPages(page = "Show") { page ->
                        TachiMenuTitle(title = page, onBack = {})
                        TachiMenuItem(text = { Text("Chapters already read") }, onClick = {})
                    }
                }
            }
        },
        KitOverlay("TachiMenuAction, TachiMenuChoice, TachiMenuCheck") {
            val icon = rememberVectorPainter(Icons.Default.Add)

            Box {
                TachiDropdownMenu(expanded = true, onDismissRequest = {}) {
                    TachiMenuAction(label = "Update", icon = icon, onClick = {})
                    TachiMenuAction(label = "Unavailable", icon = icon, onClick = {}, isEnabled = false)
                    TachiMenuDivider()
                    TachiMenuChoice(label = "Newest first", isSelected = true, onClick = {})
                    TachiMenuChoice(label = "Oldest first", isSelected = false, onClick = {})
                    TachiMenuDivider()
                    TachiMenuCheck(label = "Show read", isChecked = true, onChange = {})
                    TachiMenuDivider()
                    TachiMenuAction(label = "Remove", icon = icon, onClick = {}, isDestructive = true)
                }
            }
        },
        KitOverlay("TachiMenuLabel, TachiMenuDivider, TachiMenuPageItem") {
            Box {
                TachiDropdownMenu(expanded = true, onDismissRequest = {}) {
                    TachiMenuLabel(text = "Reading")
                    TachiMenuItem(text = { Text("Update") }, onClick = {})
                    TachiMenuDivider()
                    TachiMenuPageItem(title = "More", onClick = {})
                }
            }
        },
    )
