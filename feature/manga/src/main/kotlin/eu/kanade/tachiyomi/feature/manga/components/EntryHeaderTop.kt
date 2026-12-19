package eu.kanade.tachiyomi.feature.manga.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.LocalTachiSharedCoverKey
import eu.kanade.tachiyomi.core.ui.components.tachiSharedCover
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.screens.label
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader

const val ENTRY_COVER_TAG = "entry_cover"

private val CoverWidth = 116.dp
private val InfoIconSize = 18.dp
private const val COVER_RATIO = 2f / 3f
private const val BACKDROP_ALPHA = 0.35f
private const val TITLE_LINES = 4
private val BackdropBlur = 12.dp

/**
 * The top of J2K's header: the cover over a blurred copy of itself, with the title, the author line, the status and the
 * source beside it.
 */
@Composable
internal fun EntryHeaderTop(
    title: String,
    header: EntryHeader,
    onCoverClick: () -> Unit,
    onAccent: ((Int?) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val model = header.cover?.model
    val surface = MaterialTheme.colorScheme.surface

    Box(modifier = modifier.fillMaxWidth()) {
        if (model != null) {
            // Android blurs a view only from 12 on, where the plain faded cover still reads as a backdrop.
            val blur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(BackdropBlur) else Modifier

            EntryCoverArt(model = model, modifier = Modifier.matchParentSize().then(blur).alpha(BACKDROP_ALPHA))
        }

        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(listOf(surface.copy(alpha = 0.3f), surface))),
        )

        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverCard(model = model, title = title, onClick = onCoverClick, onAccent = onAccent)
            HeaderInfo(title = title, header = header, modifier = Modifier.weight(1f).padding(start = 16.dp))
        }
    }
}

@Composable
private fun CoverCard(
    model: Any?,
    title: String,
    onClick: () -> Unit,
    onAccent: ((Int?) -> Unit)?,
) {
    val description = stringResource(R.string.entry_cover_of, title)

    Surface(
        shape = MaterialTheme.shapes.large,
        shadowElevation = 4.dp,
        modifier =
            Modifier
                .width(CoverWidth)
                .aspectRatio(COVER_RATIO)
                .tachiSharedCover(LocalTachiSharedCoverKey.current)
                .semantics { contentDescription = description }
                .testTag(ENTRY_COVER_TAG)
                .clickable(
                    enabled = model != null,
                    onClickLabel = stringResource(R.string.entry_cover_open),
                    role = Role.Image,
                    onClick = onClick,
                ),
    ) {
        EntryCoverArt(model = model, onAccent = onAccent)
    }
}

@Composable
private fun HeaderInfo(
    title: String,
    header: EntryHeader,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
        )

        header.author?.let { author ->
            InfoLine(icon = painterResource(R.drawable.ic_person_outline_24dp), text = author)
        }

        if (header.status != PublicationStatus.UNKNOWN) {
            InfoLine(icon = statusIcon(header.status), text = stringResource(header.status.label))
        }

        Text(
            text = header.sourceName ?: stringResource(R.string.entry_source_missing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InfoLine(
    icon: Painter,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(InfoIconSize),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

// The icons 8SIX's J2K puts before the status line.
@Composable
private fun statusIcon(status: PublicationStatus): Painter =
    when (status) {
        PublicationStatus.ONGOING -> painterResource(R.drawable.ic_schedule_24dp)
        PublicationStatus.COMPLETED -> painterResource(R.drawable.ic_done_all_24dp)
        PublicationStatus.LICENSED -> painterResource(R.drawable.ic_attach_money_24dp)
        PublicationStatus.PUBLISHING_FINISHED -> rememberVectorPainter(Icons.Filled.Check)
        PublicationStatus.CANCELLED -> rememberVectorPainter(Icons.Filled.Close)
        PublicationStatus.ON_HIATUS -> painterResource(R.drawable.ic_pause_24dp)
        PublicationStatus.UNKNOWN -> painterResource(R.drawable.ic_block_24dp)
    }
