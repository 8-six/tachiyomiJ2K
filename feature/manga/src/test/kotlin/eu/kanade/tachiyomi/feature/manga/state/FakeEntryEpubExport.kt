package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CompletableDeferred

/** Records each export and answers with [result] once [gate] completes, so a test can see the export running. */
internal class FakeEntryEpubExport : EntryEpubExport {
    val exports = mutableListOf<Pair<List<String>, String>>()
    var result: EntryEpubResult = EntryEpubResult.Exported(chapters = 0, skipped = 0)
    var gate = CompletableDeferred(Unit)

    override suspend fun export(
        key: WorkKey,
        chapterPaths: List<String>,
        target: String,
    ): EntryEpubResult {
        exports += chapterPaths to target
        gate.await()

        return result
    }
}
