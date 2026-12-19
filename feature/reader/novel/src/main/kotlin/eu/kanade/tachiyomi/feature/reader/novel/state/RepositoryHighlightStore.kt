package eu.kanade.tachiyomi.feature.reader.novel.state

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.data.HighlightRepository
import eu.kanade.tachiyomi.core.domain.WorkKey

@Inject
@ContributesBinding(AppScope::class)
class RepositoryHighlightStore(
    private val repository: HighlightRepository,
) : NovelHighlightStore {
    override suspend fun highlights(key: WorkKey): List<HighlightRecord> = repository.getHighlights(key)

    override suspend fun add(highlight: HighlightRecord): Long? = repository.addHighlight(highlight)

    override suspend fun update(
        id: Long,
        color: Int,
        note: String?,
    ): Boolean = repository.updateHighlight(id = id, color = color, note = note)

    override suspend fun delete(id: Long): Boolean = repository.deleteHighlight(id)
}
