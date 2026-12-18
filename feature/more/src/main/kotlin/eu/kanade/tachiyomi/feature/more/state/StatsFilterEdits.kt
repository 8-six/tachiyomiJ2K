package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsFilter
import eu.kanade.tachiyomi.core.data.stats.StatsKey

internal fun StatsFilter.has(key: StatsKey): Boolean =
    when (key) {
        is StatsKey.Series -> key.type in seriesTypes
        is StatsKey.Status -> key.code in statuses
        is StatsKey.Language -> key.tag in languages
        is StatsKey.Source -> key.id in sources
        is StatsKey.Category -> key.id in categories
        is StatsKey.Score, is StatsKey.Length, is StatsKey.Tracker, is StatsKey.Tag, is StatsKey.StartYear -> false
    }

internal fun StatsFilter.toggle(key: StatsKey): StatsFilter =
    when (key) {
        is StatsKey.Series -> copy(seriesTypes = seriesTypes.toggle(key.type))
        is StatsKey.Status -> copy(statuses = statuses.toggle(key.code))
        is StatsKey.Language -> key.tag?.let { tag -> copy(languages = languages.toggle(tag)) } ?: this
        is StatsKey.Source -> copy(sources = sources.toggle(key.id))
        is StatsKey.Category -> copy(categories = categories.toggle(key.id))
        is StatsKey.Score, is StatsKey.Length, is StatsKey.Tracker, is StatsKey.Tag, is StatsKey.StartYear -> this
    }

internal fun StatsFilter.clear(kind: StatsFilterKind): StatsFilter =
    when (kind) {
        StatsFilterKind.SERIES_TYPE -> copy(seriesTypes = emptySet())
        StatsFilterKind.STATUS -> copy(statuses = emptySet())
        StatsFilterKind.LANGUAGE -> copy(languages = emptySet())
        StatsFilterKind.SOURCE -> copy(sources = emptySet())
        StatsFilterKind.CATEGORY -> copy(categories = emptySet())
    }

private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value
