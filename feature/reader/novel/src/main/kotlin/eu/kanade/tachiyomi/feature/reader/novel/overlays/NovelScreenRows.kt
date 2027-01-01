package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiOptionalRows
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

/** What surrounds the text, in the manga reader's order. */
@Composable
internal fun NovelScreenRows(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val default = stringResource(SharedR.string.reader_default)

    ReaderSwitchRow(
        label = stringResource(SharedR.string.reader_keep_screen_on),
        isChecked = settings.isKeepScreenOn,
        onCheckedChange = { isChecked -> onChange(settings.copy(isKeepScreenOn = isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(SharedR.string.reader_fullscreen),
        isChecked = settings.isFullscreen,
        onCheckedChange = { isChecked -> onChange(settings.copy(isFullscreen = isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(SharedR.string.reader_show_page_number),
        isChecked = settings.isPageNumberShown,
        onCheckedChange = { isChecked -> onChange(settings.copy(isPageNumberShown = isChecked)) },
    )

    // One chapter at a time always ends in the transition.
    TachiOptionalRows(isVisible = settings.readingMode != NovelReadingMode.CHAPTER) {
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_always_show_transition),
            isChecked = settings.isTransitionAlwaysShown,
            onCheckedChange = { isChecked -> onChange(settings.copy(isTransitionAlwaysShown = isChecked)) },
        )
    }

    // The other modes scroll, with no page to turn.
    TachiOptionalRows(isVisible = settings.readingMode == NovelReadingMode.PAGED) {
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_page_transitions),
            isChecked = settings.isPageAnimated,
            onCheckedChange = { isChecked -> onChange(settings.copy(isPageAnimated = isChecked)) },
        )
    }

    // Kept in the work's viewer flags, as J2K does.
    ReaderChoiceRow(
        label = stringResource(SharedR.string.reader_rotation),
        options = listOf(null) + ReaderOrientation.entries,
        selected = settings.seriesOrientation,
        optionLabel = { orientation -> orientation?.let { stringResource(it.labelRes()) } ?: default },
        onSelect = { orientation -> onChange(settings.copy(seriesOrientation = orientation)) },
    )
}
