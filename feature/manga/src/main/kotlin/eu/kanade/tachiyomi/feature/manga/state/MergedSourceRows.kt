package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.MergedMemberRecord
import eu.kanade.tachiyomi.core.domain.WorkKey
import java.util.Locale

internal fun MergedMemberRecord.toRow(
    sourceName: String?,
    usedCount: Int,
    runs: List<MergedChapterRun>,
): MergedSourceRow =
    MergedSourceRow(
        key = memberKey,
        title = title,
        sourceName = sourceName ?: memberKey.sourceId.toString(),
        isInfo = isInfo,
        hasChapterUpdates = getChapterUpdates,
        usedCount = usedCount,
        runs = runs.filter { run -> run.key == memberKey },
        isInstalled = sourceName != null,
    )

/** As J2K names a source, "MangaDex (EN)", for the names that show more than once. */
internal fun List<MergedSourceRow>.toldApart(language: (sourceId: Long) -> String?): List<MergedSourceRow> {
    val named = namedByLanguage(language)
    val counts = named.groupingBy { row -> row.sourceName }.eachCount()

    return named.map { row -> row.copy(isNameShared = counts.getValue(row.sourceName) > 1) }
}

private fun List<MergedSourceRow>.namedByLanguage(language: (sourceId: Long) -> String?): List<MergedSourceRow> {
    val counts = groupingBy { row -> row.sourceName }.eachCount()

    return map { row ->
        val code = language(row.key.sourceId)

        if (code.isNullOrBlank() || counts[row.sourceName] == 1) {
            row
        } else {
            row.copy(sourceName = "${row.sourceName} (${code.uppercase(Locale.ROOT)})")
        }
    }
}

/** Each row keeps the color it has among [shown]; a new one takes the first color nobody has. */
internal fun List<MergedSourceRow>.coloredAs(shown: List<MergedSourceRow>): List<MergedSourceRow> {
    val colors = shown.associate { row -> row.key to row.colorIndex }.filterKeys { key -> any { it.key == key } }
    val free = indices.filterNot { index -> index in colors.values }.iterator()

    return map { row -> row.copy(colorIndex = colors[row.key] ?: free.next()) }
}

internal fun MergedSourceRow.updatedBy(member: MergedMemberRecord): MergedSourceRow =
    copy(isInfo = member.isInfo, hasChapterUpdates = member.getChapterUpdates)

internal fun List<MergedMemberRecord>.recordOf(key: WorkKey): MergedMemberRecord? =
    firstOrNull { member -> member.memberKey == key }

/** The row of [key] goes [by] places on, unless that would take it past an end. */
internal fun List<MergedSourceRow>.moved(
    key: WorkKey,
    by: Int,
): List<MergedSourceRow> {
    val from = indexOfFirst { row -> row.key == key }

    return if (from < 0 || from + by !in indices) this else toMutableList().apply { add(from + by, removeAt(from)) }
}

/** The members as [rows] order them, renumbered from 0 so equal priorities can't get in the way, as J2K does. */
internal fun List<MergedMemberRecord>.inOrderOf(rows: List<MergedSourceRow>): List<MergedMemberRecord> =
    sortedBy { member -> rows.indexOfFirst { row -> row.key == member.memberKey } }
        .mapIndexed { priority, member -> member.copy(priority = priority) }
