package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.Chapter

object LibrarySmartMerge {
    private const val SCANLATOR_SEPARATOR = " & "

    fun scanlators(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()

        return value.split(SCANLATOR_SEPARATOR).distinct()
    }

    fun isEnabled(
        mode: SmartMergeMode,
        isEnabledGlobally: Boolean,
    ): Boolean =
        when (mode) {
            SmartMergeMode.FOLLOW_GLOBAL -> isEnabledGlobally
            SmartMergeMode.ENABLED -> true
            SmartMergeMode.DISABLED -> false
        }

    fun priority(workPriority: String?): List<String> = scanlators(workPriority)

    fun chapters(
        chapters: List<Chapter>,
        filteredScanlators: String?,
        scanlatorPriority: String?,
        isSmartMergeEnabled: Boolean,
    ): List<Chapter> {
        val visible = chapters.filterNot { chapter -> chapter.isBlacklisted }
        val filtered =
            if (filteredScanlators.isNullOrBlank()) {
                visible
            } else {
                val excluded = scanlators(filteredScanlators).toSet()

                visible.filter { chapter ->
                    scanlators(chapter.scanlator).none { group -> group in excluded }
                }
            }

        if (!isSmartMergeEnabled) return filtered

        return smartMerged(
            chapters = filtered,
            priority = priority(workPriority = scanlatorPriority),
        )
    }

    fun smartMerged(
        chapters: List<Chapter>,
        priority: List<String>,
    ): List<Chapter> {
        val numbers = ScanlatorCoverage.numbersByScanlator(chapters)
        val order =
            ScanlatorCoverage.order(
                scanlators = numbers.keys,
                priority = priority,
                counts = numbers.mapValues { (_, values) -> values.size },
            )
        val rankOf = order.withIndex().associate { (index, name) -> name to index }

        fun rank(chapter: Chapter): Int =
            scanlators(chapter.scanlator).minOfOrNull { group -> rankOf[group] ?: Int.MAX_VALUE } ?: Int.MAX_VALUE

        val best =
            chapters
                .filter { chapter -> ScanlatorCoverage.recognizedNumber(chapter) != null }
                .groupBy { chapter -> ScanlatorCoverage.recognizedNumber(chapter) }
                .mapValues { (_, group) ->
                    group
                        .minWithOrNull(
                            compareBy<Chapter>({ chapter -> rank(chapter) }, { chapter -> chapter.sourceOrder }),
                        )
                }

        return chapters.filter { chapter ->
            val number = ScanlatorCoverage.recognizedNumber(chapter)

            number == null || best[number] === chapter
        }
    }
}

fun LibraryEntry.applySmartMerge(settings: LibrarySmartMergeSettings = LibrarySmartMergeSettings()): LibraryEntry {
    val chapters =
        LibrarySmartMerge.chapters(
            chapters = chapters,
            filteredScanlators = details.filteredScanlators,
            scanlatorPriority = details.scanlatorPriority,
            isSmartMergeEnabled = LibrarySmartMerge.isEnabled(details.smartMergeMode, settings.isEnabledGlobally),
        )

    return copy(chapters = chapters)
}
