package eu.kanade.tachiyomi.data.settings

import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategories
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory

/** The manga categories, then the novel ones, each in the library's order. */
class RepositorySettingsCategories(
    private val repository: CategoryRepository,
) : SettingsLibraryCategories {
    override suspend fun load(): List<SettingsLibraryCategory> =
        MediaKind.entries.flatMap { kind ->
            repository.getLibraryCategories(kind).map { category ->
                SettingsLibraryCategory(
                    id = category.id,
                    name = category.displayName,
                    isNovel = kind == MediaKind.NOVEL,
                    isSubcategory = category.parentName != null,
                )
            }
        }
}
