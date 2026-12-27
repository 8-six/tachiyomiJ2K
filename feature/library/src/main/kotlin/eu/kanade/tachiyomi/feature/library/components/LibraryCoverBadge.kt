// The badge's slanted parts are drawn to its fixed height.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiCoverBadge
import eu.kanade.tachiyomi.core.ui.components.TachiCoverBadgeDefaults
import eu.kanade.tachiyomi.core.ui.components.TachiCoverBadgeText
import eu.kanade.tachiyomi.domain.library.LibraryBadge
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import eu.kanade.tachiyomi.core.ui.R as UiR

private val SlantedStartPadding = 2.dp
private val DotWidth = 10.dp
private val FlagWidth = 26.dp
private val IconSize = 12.dp
private val DividerSlant = 5.dp

/**
 * The J2K unread/download badge: one small pill with the language, the downloaded count on the
 * tertiary color and the unread count on the primary color, each part after the first cut by a
 * slanted divider. Its text is read out by the item that holds it.
 */
@Composable
internal fun LibraryCoverBadge(
    badge: LibraryBadge,
    modifier: Modifier = Modifier,
) {
    if (!badge.isVisible) return

    val flag = badge.flagRes()
    val hasDownload = badge.download != LibraryDownloadBadge.Hidden

    TachiCoverBadge(modifier = modifier.clearAndSetSemantics {}) {
        // As in J2K, the flag fills the first part edge to edge, and the next part's slant cuts over it.
        if (flag != null) {
            Image(
                painter = painterResource(flag),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(width = FlagWidth, height = TachiCoverBadgeDefaults.MinHeight),
            )
        }

        DownloadSegment(download = badge.download, isSlanted = flag != null)
        UnreadSegment(unread = badge.unread, isSlanted = flag != null || hasDownload)
    }
}

@Composable
private fun DownloadSegment(
    download: LibraryDownloadBadge,
    isSlanted: Boolean,
) {
    val colors = MaterialTheme.colorScheme

    when (download) {
        LibraryDownloadBadge.Hidden -> {
        }

        LibraryDownloadBadge.Local -> {
            BadgeSegment(color = colors.tertiary, contentColor = colors.onTertiary, isSlanted = isSlanted) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_file_download_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(IconSize),
                )
            }
        }

        is LibraryDownloadBadge.Count -> {
            BadgeSegment(
                text = download.count.toString(),
                color = colors.tertiary,
                contentColor = colors.onTertiary,
                isSlanted = isSlanted,
            )
        }
    }
}

@Composable
private fun UnreadSegment(
    unread: LibraryUnreadBadge,
    isSlanted: Boolean,
) {
    val colors = MaterialTheme.colorScheme

    when (unread) {
        LibraryUnreadBadge.Hidden -> {
        }

        LibraryUnreadBadge.Dot -> {
            Box(
                modifier =
                    Modifier
                        .width(DotWidth)
                        .fillMaxHeight()
                        .heightIn(min = TachiCoverBadgeDefaults.MinHeight)
                        .background(colors.primary, if (isSlanted) SlantedStartShape else RectangleShape),
            )
        }

        is LibraryUnreadBadge.Count -> {
            BadgeSegment(
                text = unread.count.toString(),
                color = colors.primary,
                contentColor = colors.onPrimary,
                isSlanted = isSlanted,
            )
        }
    }
}

private fun LibraryBadge.flagRes(): Int? = languageTag?.let(::languageFlagRes)

internal val LibraryBadge.isVisible: Boolean
    get() =
        flagRes() != null ||
            download != LibraryDownloadBadge.Hidden ||
            unread != LibraryUnreadBadge.Hidden

// A part whose start edge leans back at the bottom, over the part before it, as J2K cuts its dividers.
private val SlantedStartShape =
    object : Shape {
        override fun createOutline(
            size: Size,
            layoutDirection: LayoutDirection,
            density: Density,
        ): Outline {
            val slant = with(density) { DividerSlant.toPx() }

            return Outline.Generic(
                Path().apply {
                    moveTo(x = 0f, y = 0f)
                    lineTo(x = size.width, y = 0f)
                    lineTo(x = size.width, y = size.height)
                    lineTo(x = -slant, y = size.height)
                    close()
                },
            )
        }
    }

@Composable
private fun BadgeSegment(
    text: String,
    color: Color,
    contentColor: Color,
    isSlanted: Boolean = false,
) {
    BadgeSegment(color = color, contentColor = contentColor, isSlanted = isSlanted) {
        TachiCoverBadgeText(text = text, color = contentColor)
    }
}

@Composable
private fun BadgeSegment(
    color: Color,
    contentColor: Color,
    isSlanted: Boolean = false,
    content: @Composable () -> Unit,
) {
    val endPadding = TachiCoverBadgeDefaults.Padding

    Box(
        modifier =
            Modifier
                .fillMaxHeight()
                .heightIn(min = TachiCoverBadgeDefaults.MinHeight)
                .background(color, if (isSlanted) SlantedStartShape else RectangleShape)
                .padding(start = if (isSlanted) SlantedStartPadding else endPadding, end = endPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
    }
}

@Preview
@Composable
private fun LibraryCoverBadgePreview() {
    TachiTheme(dynamicColor = false) {
        LibraryCoverBadge(
            badge =
                LibraryBadge(
                    unread = LibraryUnreadBadge.Count(12),
                    download = LibraryDownloadBadge.Count(3),
                    languageTag = "en",
                ),
        )
    }
}
