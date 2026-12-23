package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsFilter
import eu.kanade.tachiyomi.core.data.stats.StatsGroup
import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.core.data.stats.StatsOptions
import eu.kanade.tachiyomi.core.data.stats.StatsPeriodWork
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.more.R

/** The name of a group; values J2K leaves out (not rated, not tracked and so on) read as fixed names. */
internal fun StatsKey.toLabel(environment: StatsEnvironment): StatsLabel =
    when (this) {
        is StatsKey.Series -> {
            StatsLabel.Series(type)
        }

        is StatsKey.Status -> {
            StatsLabel.Status(code)
        }

        is StatsKey.Length -> {
            StatsLabel.Named(lengthName(first = first, last = last))
        }

        is StatsKey.Source -> {
            StatsLabel.Named(environment.sourceName(id) ?: id.toString())
        }

        is StatsKey.Tag -> {
            StatsLabel.Named(name)
        }

        is StatsKey.Score, is StatsKey.Language, is StatsKey.Tracker, is StatsKey.Category, is StatsKey.StartYear -> {
            optionalLabel(environment)
        }
    }

private fun StatsKey.optionalLabel(environment: StatsEnvironment): StatsLabel =
    when (this) {
        is StatsKey.Score -> {
            value?.let(::numberLabel) ?: missing(R.string.stats_not_rated)
        }

        is StatsKey.Language -> {
            tag?.let(StatsLabel::Language) ?: missing(R.string.stats_status_unknown)
        }

        is StatsKey.Tracker -> {
            syncId?.let { id -> trackerLabel(id, environment) } ?: missing(R.string.stats_not_tracked)
        }

        is StatsKey.Category -> {
            name?.let(StatsLabel::Named) ?: missing(R.string.stats_default_category)
        }

        is StatsKey.StartYear -> {
            year?.let(::numberLabel) ?: missing(R.string.stats_not_started)
        }

        is StatsKey.Series, is StatsKey.Status, is StatsKey.Length, is StatsKey.Source, is StatsKey.Tag -> {
            toLabel(environment)
        }
    }

private fun numberLabel(value: Int): StatsLabel = StatsLabel.Named(value.toString())

private fun missing(name: Int): StatsLabel = StatsLabel.Resource(name)

private fun trackerLabel(
    syncId: Int,
    environment: StatsEnvironment,
): StatsLabel = StatsLabel.Named(environment.trackerName(syncId) ?: syncId.toString())

private fun lengthName(
    first: Int,
    last: Int?,
): String =
    when (last) {
        null -> "$first+"
        first -> first.toString()
        else -> "$first–$last"
    }

internal fun StatsGroup.toRow(
    environment: StatsEnvironment,
    filter: StatsFilter,
): StatsDetailsRow =
    StatsDetailsRow(
        label = key.toLabel(environment),
        count = count,
        meanScore = meanScore,
        chaptersRead = chaptersRead,
        totalChapters = totalChapters,
        readDuration = readDuration,
        scope = key.toScope(filter),
    )

internal fun List<StatsDetailsRow>.filterEmpty(stat: StatsStat): List<StatsDetailsRow> =
    when (stat) {
        StatsStat.SCORE, StatsStat.LENGTH -> filter { row -> row.count > 0 }

        StatsStat.SERIES_TYPE,
        StatsStat.STATUS,
        StatsStat.READ_DURATION,
        StatsStat.LANGUAGE,
        StatsStat.SOURCE,
        StatsStat.TRACKER,
        StatsStat.CATEGORY,
        StatsStat.TAG,
        StatsStat.START_YEAR,
        -> this
    }

internal fun StatsPeriodWork.toRow(environment: StatsEnvironment): StatsDetailsRow =
    StatsDetailsRow(
        label = StatsLabel.Named(title),
        count = chapters,
        chaptersRead = chapters,
        readDuration = readDuration,
        sublabel = environment.sourceName(sourceId) ?: sourceId.toString(),
        workKey = WorkKey(sourceId = sourceId, path = path),
    )

/** The filter chips that have a choice to make: more than one value, or one already picked. */
internal fun StatsOptions.toFilterGroups(
    filter: StatsFilter,
    environment: StatsEnvironment,
): List<StatsFilterGroup> {
    val keys =
        mapOf(
            StatsFilterKind.SERIES_TYPE to seriesTypes.map(StatsKey::Series),
            StatsFilterKind.STATUS to (STATUS_ONGOING..STATUS_ON_HIATUS).map(StatsKey::Status),
            StatsFilterKind.LANGUAGE to languages.map(StatsKey::Language),
            StatsFilterKind.SOURCE to sources.map(StatsKey::Source),
            StatsFilterKind.CATEGORY to
                categories.map { category -> StatsKey.Category(category.id, category.name.ifEmpty { null }) },
        )

    val groups =
        keys.mapNotNull { (kind, values) ->
            StatsFilterGroup(
                kind = kind,
                choices =
                    values.map { key ->
                        StatsFilterChoice(key = key, label = key.toLabel(environment), isSelected = filter.has(key))
                    },
            ).takeIf { group -> group.choices.size > 1 || group.isActive }
        }

    return groups.filter { group ->
        when (group.kind) {
            StatsFilterKind.SOURCE -> filter.languages.isEmpty()
            StatsFilterKind.LANGUAGE -> filter.sources.isEmpty()
            StatsFilterKind.SERIES_TYPE, StatsFilterKind.STATUS, StatsFilterKind.CATEGORY -> true
        }
    }
}

private const val STATUS_ONGOING = 1
private const val STATUS_ON_HIATUS = 6
