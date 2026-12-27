package eu.kanade.tachiyomi.feature.migration.components

import android.icu.text.ListFormatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationError
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationSide
import java.util.Locale

private const val UNMATCHED_SHOWN = 8

/** "40, 38 and 2", as the language of the app joins a list. */
internal fun List<String?>.joined(locale: Locale): String = ListFormatter.getInstance(locale).format(filterNotNull())

internal val textLocale: Locale
    @ReadOnlyComposable
    @Composable
    get() = LocalConfiguration.current.locales[0]

/** The plural [id] of [count], or null when there is nothing to count. */
@ReadOnlyComposable
@Composable
internal fun counted(
    id: Int,
    count: Int,
): String? = if (count > 0) pluralCount(id = id, count = count) else null

@ReadOnlyComposable
@Composable
internal fun pluralCount(
    id: Int,
    count: Int,
): String =
    pluralStringResource(
        id = id,
        count = count,
        formatArgs = arrayOf<Any>(count),
    )

@ReadOnlyComposable
@Composable
internal fun sourceLabel(side: MigrationSide): String =
    side.sourceName ?: stringResource(R.string.migration_unknown_source)

/** The first few chapters without a pair and how many more there are. */
@ReadOnlyComposable
@Composable
internal fun unmatchedNames(state: MigrationPlanSummary): String {
    val shown = state.unmatched.take(UNMATCHED_SHOWN)
    val rest = counted(id = R.plurals.migration_more, count = state.unmatched.size - shown.size)

    return (shown + rest).joined(textLocale)
}

@ReadOnlyComposable
@Composable
internal fun migrationErrorMessage(error: MigrationError): String =
    stringResource(
        when (error) {
            MigrationError.FORMAT_MISMATCH -> R.string.migration_error_format_mismatch
            MigrationError.SAME_WORK -> R.string.migration_error_same_work
            MigrationError.ENTRY_MISSING -> R.string.migration_error_entry_missing
            MigrationError.DESTINATION_FETCH_FAILED -> R.string.migration_error_destination_fetch_failed
            MigrationError.APPLY_FAILED -> R.string.migration_error_apply_failed
        },
    )
