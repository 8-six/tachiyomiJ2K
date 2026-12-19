package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateEngine
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateProgress
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateReport
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings

internal class FakeLibraryUpdateEngine(
    private val report: (LibraryUpdateRequest) -> LibraryUpdateReport = { request ->
        LibraryUpdateReport(request.target)
    },
    private val progress: List<LibraryUpdateProgress> = emptyList(),
) : LibraryUpdateEngine {
    val requests = mutableListOf<LibraryUpdateRequest>()
    val settings = mutableListOf<LibraryUpdateSettings>()

    override suspend fun run(
        request: LibraryUpdateRequest,
        settings: LibraryUpdateSettings,
        onProgress: suspend (LibraryUpdateProgress) -> Unit,
    ): LibraryUpdateReport {
        requests.add(request)
        this.settings.add(settings)
        progress.forEach { step -> onProgress(step) }

        return report(request)
    }
}
