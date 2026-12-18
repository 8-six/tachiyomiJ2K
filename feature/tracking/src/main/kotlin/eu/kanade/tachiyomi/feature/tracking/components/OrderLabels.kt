package eu.kanade.tachiyomi.feature.tracking.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataOrders
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.items
import java.util.Locale

private const val ORDER_SEPARATOR = " › "

@StringRes
internal fun TrackerDetailsOrder.titleRes(): Int =
    when (this) {
        TrackerDetailsOrder.TRACKERS -> R.string.tracker_details_per_tracker
        TrackerDetailsOrder.TITLES -> R.string.tracker_title_style
        TrackerDetailsOrder.MANGABAKA_TITLES -> R.string.mangabaka_title_language
        TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES -> R.string.mangabaka_cover_language
    }

/** What the dialog says above the list, after how to reorder it. */
@StringRes
internal fun TrackerDetailsOrder.infoRes(): Int =
    when (this) {
        TrackerDetailsOrder.TRACKERS -> R.string.tracker_details_trackers_info
        TrackerDetailsOrder.TITLES -> R.string.tracker_title_style_summary
        TrackerDetailsOrder.MANGABAKA_TITLES -> R.string.mangabaka_title_order_info
        TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES -> R.string.mangabaka_cover_language_info
    }

// The summary when every entry is off; only the orders that allow it have one.
@StringRes
private fun TrackerDetailsOrder.noneRes(): Int =
    when (this) {
        TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES -> R.string.mangabaka_cover_language_any

        TrackerDetailsOrder.TRACKERS,
        TrackerDetailsOrder.TITLES,
        TrackerDetailsOrder.MANGABAKA_TITLES,
        -> R.string.tracker_details_none
    }

/** Each entry's label by its key: tracker names, title styles or language names, as J2K labels them. */
@Composable
internal fun orderLabels(
    order: TrackerDetailsOrder,
    state: TrackerDetailsUiState,
): Map<String, String> {
    val keys = state.settings.items(order).map { it.key }

    return keys.associateWith { key ->
        when (order) {
            TrackerDetailsOrder.TRACKERS -> state.trackerNames[key] ?: key
            TrackerDetailsOrder.TITLES -> stringResource(titleStyleRes(key))
            TrackerDetailsOrder.MANGABAKA_TITLES -> mangaBakaTitleLabel(key)
            TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES -> coverLanguageLabel(key)
        }
    }
}

/** The entries that are on, first to last, as J2K's summary of an ordered list. */
@Composable
internal fun orderSummary(
    order: TrackerDetailsOrder,
    state: TrackerDetailsUiState,
): String {
    val labels = orderLabels(order, state)

    return TrackMetadataOrders
        .enabledKeys(state.settings.items(order))
        .joinToString(ORDER_SEPARATOR) { labels[it] ?: it }
        .ifEmpty { stringResource(order.noneRes()) }
}

@StringRes
private fun titleStyleRes(style: String): Int =
    when (style) {
        MetadataOptions.TITLE_ROMAJI -> R.string.tracker_title_style_romaji
        MetadataOptions.TITLE_NATIVE -> R.string.tracker_title_style_native
        else -> R.string.tracker_title_style_english
    }

@Composable
private fun mangaBakaTitleLabel(code: String): String =
    when (code) {
        MangaBakaMetadataOptions.TITLE_NATIVE -> stringResource(R.string.mangabaka_title_native)
        MangaBakaMetadataOptions.TITLE_ROMANIZED -> stringResource(R.string.mangabaka_title_romanized)
        else -> languageName(code)
    }

@Composable
private fun coverLanguageLabel(code: String): String =
    if (code == MangaBakaMetadataOptions.LANGUAGE_ORIGINAL) {
        stringResource(R.string.mangabaka_cover_language_original)
    } else {
        languageName(code)
    }

// The language in its own words with its code, as J2K shows it: "Português (pt-br)".
private fun languageName(code: String): String {
    val locale = Locale.forLanguageTag(code)

    return locale.getDisplayName(locale).replaceFirstChar(Char::uppercaseChar) + " ($code)"
}
