// The covers it draws keep their proportions at every density and corner setting.
@file:Suppress("ktlint:tachi:fixed-gap", "ktlint:tachi:fixed-shape")

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.coverBadgeOverhang
import eu.kanade.tachiyomi.domain.library.LibraryBadge
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode

private const val COVER_ASPECT = 0.75f
private const val SHORT_TITLE = 0.6f
private val BoxInset = 20.dp
private val CardGap = 16.dp
private val LineGap = 5.dp
private val SourceInset = 4.dp

/** A work of the preview, with what its badge counts. */
@Immutable
private data class SampleWork(
    val unread: Int,
    val downloads: Int,
    val source: String,
    val isNovel: Boolean = false,
)

private val SampleWorks =
    listOf(
        SampleWork(unread = 12, downloads = 3, source = "M"),
        SampleWork(unread = 5, downloads = 0, source = "C"),
        SampleWork(unread = 21, downloads = 8, source = "N", isNovel = true),
    )

/** Three covers with the badges that [badges] turns on. */
@Composable
internal fun LibraryBadgesPreview(
    badges: LibraryBadgeSettings,
    isSourceShown: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = TachiTokens.ListHorizontalMargin)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                .padding(BoxInset)
                .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(CardGap),
    ) {
        SampleWorks.forEach { work ->
            SampleCard(
                work = work,
                badges = badges,
                isSourceShown = isSourceShown,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SampleCard(
    work: SampleWork,
    badges: LibraryBadgeSettings,
    isSourceShown: Boolean,
    modifier: Modifier = Modifier,
) {
    val language = LocalConfiguration.current.locales[0].toLanguageTag()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LineGap)) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(COVER_ASPECT)) {
            PreviewCover(modifier = Modifier.fillMaxSize())
            LibraryCoverBadge(
                badge = work.badge(badges = badges, language = language),
                modifier = Modifier.align(Alignment.TopStart).coverBadgeOverhang(),
            )

            if (isSourceShown) {
                LibrarySourceBadge(
                    sourceName = work.source,
                    modifier = Modifier.align(Alignment.TopEnd).padding(SourceInset),
                )
            }

            if (work.isNovel) {
                LibraryNovelMark(
                    size = SmallNovelMarkSize,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = NovelMarkOverhang, y = NovelMarkOverhang),
                )
            }
        }

        PreviewBar(modifier = Modifier.fillMaxWidth())
        PreviewBar(modifier = Modifier.fillMaxWidth(SHORT_TITLE))
    }
}

private fun SampleWork.badge(
    badges: LibraryBadgeSettings,
    language: String,
): LibraryBadge =
    LibraryBadge(
        unread =
            when (badges.unreadMode) {
                UnreadBadgeMode.NONE -> LibraryUnreadBadge.Hidden
                UnreadBadgeMode.DOT -> LibraryUnreadBadge.Dot
                UnreadBadgeMode.COUNT -> LibraryUnreadBadge.Count(unread)
            },
        download =
            if (badges.isDownloadBadgeShown && downloads > 0) {
                LibraryDownloadBadge.Count(downloads)
            } else {
                LibraryDownloadBadge.Hidden
            },
        languageTag = language.takeIf { badges.isLanguageBadgeShown },
    )
