package eu.kanade.tachiyomi.data.backup

import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import eu.kanade.tachiyomi.data.database.models.ContentType
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX: novel support keeps each entry's and category's type through a backup
class BackupMangaContentTypeTest {
    private fun roundTrip(manga: BackupManga) =
        ProtoBuf.decodeFromByteArray(BackupManga.serializer(), ProtoBuf.encodeToByteArray(BackupManga.serializer(), manga))

    private fun roundTrip(category: BackupCategory) =
        ProtoBuf.decodeFromByteArray(BackupCategory.serializer(), ProtoBuf.encodeToByteArray(BackupCategory.serializer(), category))

    @Test
    fun `a novel and its manual choice survive a round trip`() {
        val manga = roundTrip(BackupManga(source = 1, url = "/n", contentType = ContentType.NOVEL, contentTypeLocked = true))
        val impl = manga.getMangaImpl()
        assertEquals(ContentType.NOVEL, impl.contentType)
        assertTrue(impl.contentTypeLocked)
    }

    @Test
    fun `entries from older backups are manga without a manual choice`() {
        val impl = roundTrip(BackupManga(source = 1, url = "/m")).getMangaImpl()
        assertEquals(ContentType.MANGA, impl.contentType)
        assertFalse(impl.contentTypeLocked)
    }

    @Test
    fun `an unknown type from a newer backup reads as manga`() {
        assertEquals(ContentType.MANGA, roundTrip(BackupManga(source = 1, url = "/x", contentType = 7)).getMangaImpl().contentType)
    }

    @Test
    fun `category type survives a round trip and defaults to manga`() {
        assertEquals(ContentType.NOVEL, roundTrip(BackupCategory("Novels", contentType = ContentType.NOVEL)).getCategoryImpl().contentType)
        assertEquals(ContentType.MANGA, roundTrip(BackupCategory("Old")).getCategoryImpl().contentType)
    }
}
