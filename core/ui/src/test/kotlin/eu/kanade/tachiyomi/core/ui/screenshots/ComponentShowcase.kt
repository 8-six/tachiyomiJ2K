package eu.kanade.tachiyomi.core.ui.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.R
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LibraryBadge
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiPrimaryTabs
import eu.kanade.tachiyomi.core.ui.components.TachiSearchField
import eu.kanade.tachiyomi.core.ui.components.TachiSegmentedButtons
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import eu.kanade.tachiyomi.domain.library.LibraryBadge as DomainLibraryBadge

private val CoverWidth = 96.dp
private val CoverHeight = 136.dp
private const val BITMAP_WIDTH = 192
private const val BITMAP_HEIGHT = 272
private const val BITMAP_HALF = 96
private const val BITMAP_DIVIDER = 136

@Composable
fun ComponentShowcase(modifier: Modifier = Modifier) {
    val spacing = LocalTachiSpacing.current
    val cover = remember { showcaseBitmap() }
    val query = remember { mutableStateOf("Blue Period") }
    val tabs = remember { listOf(TachiTab("Manga"), TachiTab("Novel")) }
    val segments = remember { listOf("Grid", "List") }
    val badge =
        remember {
            DomainLibraryBadge(
                unread = LibraryUnreadBadge.Count(12),
                download = LibraryDownloadBadge.Count(3),
                languageTag = "en",
            )
        }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.medium),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            TachiSearchField(
                query = query.value,
                onQueryChange = { query.value = it },
                placeholder = stringResource(R.string.ui_search),
            )

            TachiPrimaryTabs(tabs = tabs, selectedIndex = 0, onSelect = {})

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                TachiFilterChip(label = "English", selected = true, onClick = {})
                TachiFilterChip(label = "Completed", selected = false, onClick = {})
            }

            TachiSegmentedButtons(options = segments, selectedIndex = 0, onSelect = {})

            LibraryBadge(badge = badge, kind = MediaKind.NOVEL)

            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(
                    model = cover,
                    contentDescription = "Cover",
                    modifier = Modifier.width(CoverWidth).height(CoverHeight),
                    crossfadeMillis = 0,
                )

                Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                    TachiButton(text = stringResource(R.string.ui_retry), onClick = {})
                    TachiIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.ui_retry),
                        onClick = {},
                    )
                }
            }
        }
    }
}

@Composable
fun StatesShowcase(modifier: Modifier = Modifier) {
    val spacing = LocalTachiSpacing.current

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        ) {
            EmptyState(
                title = "Library is empty",
                message = "Add series from Browse",
                actionLabel = "Browse",
                onAction = {},
                icon = Icons.Default.Info,
            )
            LoadingState()
            ErrorState(
                title = "Could not load",
                message = "Check your connection",
                onRetry = {},
            )
        }
    }
}

private fun showcaseBitmap(): Bitmap {
    val bitmap = Bitmap.createBitmap(BITMAP_WIDTH, BITMAP_HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()

    paint.color = 0xFFE65100.toInt()
    canvas.drawRect(0f, 0f, BITMAP_HALF.toFloat(), BITMAP_HEIGHT.toFloat(), paint)
    paint.color = 0xFF1565C0.toInt()
    canvas.drawRect(BITMAP_HALF.toFloat(), 0f, BITMAP_WIDTH.toFloat(), BITMAP_HEIGHT.toFloat(), paint)
    paint.color = 0xFFFDD835.toInt()
    canvas.drawRect(0f, BITMAP_DIVIDER.toFloat(), BITMAP_WIDTH.toFloat(), BITMAP_HEIGHT.toFloat(), paint)

    return bitmap
}
