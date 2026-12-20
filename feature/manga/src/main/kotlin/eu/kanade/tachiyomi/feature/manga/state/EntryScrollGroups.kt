package eu.kanade.tachiyomi.feature.manga.state

private val VolumeRegex = Regex("""(vol|volume)\.? *([0-9]+)?""", RegexOption.IGNORE_CASE)
private val SeasonRegex = Regex("""(Season |S)([0-9]+)?""")

/** J2K's `getVolumeNumber`: the number from the volume pattern alone. */
internal fun volumeGroup(name: String): Int? = groupIn(name, VolumeRegex)

/** J2K's `getSeasonNumber`: the number from the season pattern alone. */
internal fun seasonGroup(name: String): Int? = groupIn(name, SeasonRegex)

// J2K's getGroupNumber: a volume match wins even without a number, then a season match.
internal fun groupNumber(name: String): Int? {
    val match = VolumeRegex.find(name) ?: SeasonRegex.find(name)

    return groupOf(match)
}

private fun groupIn(
    name: String,
    regex: Regex,
): Int? = groupOf(regex.find(name))

private fun groupOf(match: MatchResult?): Int? = match?.run { groupValue(groups[2]) }

private fun groupValue(group: MatchGroup?): Int? = group?.run { value.toIntOrNull() }
