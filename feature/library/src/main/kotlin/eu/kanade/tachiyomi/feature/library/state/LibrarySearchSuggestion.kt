package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryEntry
import kotlin.random.Random

/** J2K picks a new search hint at most every two hours. */
internal const val SEARCH_SUGGESTION_INTERVAL_MILLIS = 2L * 60 * 60 * 1000

private const val HOUR_MILLIS = 60L * 60 * 1000
private const val SUGGESTION_LENGTH = 30
private const val SUGGESTION_KINDS = 5
private const val TITLE_SUGGESTION = 3
private const val SOURCE_SUGGESTION = 4
private const val TAG_PAIR = 1
private const val NEGATED_TAG_PAIR = 2
private const val POPULAR_TAGS = 8
private const val RECENT_ENTRIES = 50
private const val MIN_PAIR_CHOICES = 2
private const val ELLIPSIS = "…"

/** J2K seeds the pick with the current hour, so the same hint holds for the whole hour. */
internal fun searchSuggestionRandom(nowMillis: Long): Random = Random(nowMillis - nowMillis % HOUR_MILLIS)

/**
 * J2K's library search hint: a random source or title, one of the tags read most, or a pair of
 * short tags, the second sometimes negated. Empty when the library has nothing to offer.
 */
internal fun librarySearchSuggestion(
    entries: List<LibraryEntry>,
    random: Random,
): String =
    when (val kind = random.nextInt(from = 0, until = SUGGESTION_KINDS)) {
        SOURCE_SUGGESTION -> {
            val source = entries.distinctBy { entry -> entry.key.sourceId }.randomOrNull(random)

            source
                ?.run { details.source.name }
                .orEmpty()
                .chopByWords(SUGGESTION_LENGTH)
        }

        TITLE_SUGGESTION -> {
            entries
                .randomOrNull(random)
                ?.title
                .orEmpty()
                .chopByWords(SUGGESTION_LENGTH)
        }

        else -> {
            tagSuggestion(tags = recentTags(entries), kind = kind, random = random)
        }
    }

// J2K takes tags from the works read last.
private fun recentTags(entries: List<LibraryEntry>): List<String> =
    entries
        .asSequence()
        .filter { entry -> entry.details.activity.lastReadAt != null }
        .sortedByDescending { entry -> entry.details.activity.lastReadAt }
        .take(RECENT_ENTRIES)
        .flatMap { entry -> entry.details.content.tags }
        .map(String::trim)
        .filter(String::isNotBlank)
        .toList()

private fun tagSuggestion(
    tags: List<String>,
    kind: Int,
    random: Random,
): String {
    val distinctTags = tags.distinct()
    // Pairs come from the shorter half of the tags; J2K looped forever with only one choice there.
    val pairChoices = distinctTags.size / 2 - 2

    if ((kind == TAG_PAIR || kind == NEGATED_TAG_PAIR) && pairChoices >= MIN_PAIR_CHOICES) {
        val shortest = distinctTags.sortedBy { tag -> tag.length }
        val first = random.nextInt(from = 0, until = pairChoices)
        val drawn = random.nextInt(from = 0, until = pairChoices - 1)
        val second = if (drawn >= first) drawn + 1 else drawn
        val separator = if (kind == NEGATED_TAG_PAIR) ", -" else ", "

        return shortest[first] + separator + shortest[second]
    }

    val counts = tags.groupingBy { tag -> tag }.eachCount()

    return distinctTags
        .sortedByDescending { tag -> counts[tag] }
        .take(POPULAR_TAGS)
        .randomOrNull(random)
        .orEmpty()
}

// J2K keeps whole words up to the limit, and cuts a single long word with an ellipsis.
private fun String.chopByWords(count: Int): String {
    val words = split(" ")
    val first = words.first()

    return when {
        length <= count -> this

        first.length > count -> first.take(count - ELLIPSIS.length) + ELLIPSIS

        // Each prefix of whole words is longer than the last, so the last that fits is the longest.
        else -> words.drop(1).runningFold(first) { kept, word -> "$kept $word" }.last { kept -> kept.length <= count }
    }
}
