package eu.kanade.tachiyomi.data.backup.models

import eu.kanade.tachiyomi.data.database.models.Category
import eu.kanade.tachiyomi.data.database.models.CategoryImpl
import eu.kanade.tachiyomi.data.database.models.ContentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
class BackupCategory(
    @ProtoNumber(1) var name: String,
    @ProtoNumber(2) var order: Int = 0,
    // @ProtoNumber(3) val updateInterval: Int = 0, 1.x value not used in 0.x
    // Bump by 100 to specify this is a 0.x value
    @ProtoNumber(100) var flags: Int = 0,
    // J2K Specific values
    @ProtoNumber(800) var mangaSort: Char? = null,
    // KMK -->
    @ProtoNumber(803) var parentName: String? = null,
    @ProtoNumber(804) var trackerStatus: Int = 0,
    @ProtoNumber(805) var updateInterval: Int = 0,
    // KMK <--
    // 8SIX -->
    @ProtoNumber(806) var dateAdded: Long = 0,
    @ProtoNumber(807) var dateModified: Long = 0,
    @ProtoNumber(808) var contentType: Int = 0,
    // 8SIX <--
) {
    fun getCategoryImpl(): CategoryImpl =
        CategoryImpl().apply {
            name = this@BackupCategory.name
            flags = this@BackupCategory.flags
            order = this@BackupCategory.order
            mangaSort = this@BackupCategory.mangaSort
            trackerStatus = this@BackupCategory.trackerStatus
            updateInterval = this@BackupCategory.updateInterval
            // 8SIX -->
            dateAdded = this@BackupCategory.dateAdded
            dateModified = this@BackupCategory.dateModified
            contentType = ContentType.sanitize(this@BackupCategory.contentType)
            // 8SIX <--
        }

    companion object {
        fun copyFrom(category: Category): BackupCategory =
            BackupCategory(
                name = category.name,
                order = category.order,
                flags = category.flags,
                mangaSort = category.mangaSort,
                parentName = category.parentName,
                trackerStatus = category.trackerStatus,
                updateInterval = category.updateInterval,
                // 8SIX -->
                dateAdded = category.dateAdded,
                dateModified = category.dateModified,
                contentType = category.contentType,
                // 8SIX <--
            )
    }
}
