package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.R
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import java.util.Locale
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR
import eu.kanade.tachiyomi.domain.library.LibraryBadge as DomainLibraryBadge

private val BadgeIconSize = 16.dp
private val BadgeDotSize = 8.dp
private val BadgeGap = 2.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryBadge(
    badge: DomainLibraryBadge,
    kind: MediaKind,
    modifier: Modifier = Modifier,
) {
    val languageTag = badge.languageTag

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(BadgeGap),
        verticalArrangement = Arrangement.spacedBy(BadgeGap),
    ) {
        UnreadBadge(unread = badge.unread)
        DownloadBadge(download = badge.download)

        if (languageTag != null) LanguageBadge(languageTag = languageTag)
        if (kind == MediaKind.NOVEL) NovelBadge()
    }
}

@Composable
private fun UnreadBadge(unread: LibraryUnreadBadge) {
    when (unread) {
        LibraryUnreadBadge.Hidden -> {
        }

        LibraryUnreadBadge.Dot -> {
            val description = stringResource(R.string.ui_badge_unread)

            Box(
                modifier =
                    Modifier
                        .size(BadgeDotSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clearAndSetSemantics { contentDescription = description },
            )
        }

        is LibraryUnreadBadge.Count -> {
            val description =
                pluralStringResource(
                    id = R.plurals.ui_badge_unread_chapters,
                    count = unread.count,
                    formatArgs = arrayOf<Any>(unread.count),
                )

            BadgeChip(
                text = unread.count.toString(),
                contentDescription = description,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun DownloadBadge(download: LibraryDownloadBadge) {
    when (download) {
        LibraryDownloadBadge.Hidden -> {
        }

        LibraryDownloadBadge.Local -> {
            val description = stringResource(R.string.ui_badge_on_device)
            val icon = painterResource(R.drawable.ic_file_download_24dp)

            BadgeChip(
                icon = icon,
                contentDescription = description,
                color = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
            )
        }

        is LibraryDownloadBadge.Count -> {
            val description =
                pluralStringResource(
                    id = R.plurals.ui_badge_downloaded_chapters,
                    count = download.count,
                    formatArgs = arrayOf<Any>(download.count),
                )
            val icon = painterResource(R.drawable.ic_file_download_24dp)

            BadgeChip(
                text = download.count.toString(),
                icon = icon,
                contentDescription = description,
                color = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
            )
        }
    }
}

@Composable
private fun LanguageBadge(languageTag: String) {
    val language = languageTag.uppercase(Locale.ROOT)
    val description = stringResource(R.string.ui_badge_language, language)

    BadgeChip(text = language, contentDescription = description)
}

@Composable
private fun NovelBadge() {
    val description = stringResource(R.string.ui_badge_novel)
    val icon = painterResource(DesignSystemR.drawable.ic_novels_outline_24dp)

    BadgeChip(text = description, icon = icon, contentDescription = description)
}

@Composable
private fun BadgeChip(
    contentDescription: String,
    text: String? = null,
    icon: Painter? = null,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Surface(
        modifier = Modifier.clearAndSetSemantics { this.contentDescription = contentDescription },
        shape = MaterialTheme.shapes.extraSmall,
        color = color,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TachiTokens.Spacing, vertical = BadgeGap),
            horizontalArrangement = Arrangement.spacedBy(BadgeGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    modifier = Modifier.size(BadgeIconSize),
                )
            }

            if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
    }
}
