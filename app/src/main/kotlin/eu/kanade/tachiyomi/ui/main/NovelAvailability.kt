package eu.kanade.tachiyomi.ui.main

import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface NovelAvailability {
    val available: Flow<Boolean?>
}

fun novelAvailabilityFlow(
    hasLibraryNovel: Flow<Boolean>,
    hasInstalledPlugin: Flow<Boolean>,
): Flow<Boolean?> =
    hasLibraryNovel
        .combine(flow = hasInstalledPlugin) { inLibrary, hasPlugin -> inLibrary || hasPlugin }
        .distinctUntilChanged()

fun LibraryRepository.favoriteNovelAvailability(): Flow<Boolean> =
    getLibraryStream().map { works -> works.any { work -> work.kind == MediaKind.NOVEL && work.isFavorite } }

fun NovelPluginManager.installedPluginAvailability(): Flow<Boolean> = installed.map { plugins -> plugins.isNotEmpty() }
