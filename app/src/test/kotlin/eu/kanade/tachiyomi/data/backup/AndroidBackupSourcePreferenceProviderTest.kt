package eu.kanade.tachiyomi.data.backup

import android.content.Context
import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.core.backup.BackupPreferenceValue
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AndroidBackupSourcePreferenceProviderTest {
    @Test
    fun `stores cover installed configurable sources and only valid source preference keys`() {
        val context: Context = RuntimeEnvironment.getApplication()
        val sourceIds = listOf(42L, 43L, 99L)
        val files = sourceIds.map { "source_$it" } + listOf("extension_repos", "backup_preferences")

        files.forEach { name ->
            context
                .getSharedPreferences(name, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }

        context
            .getSharedPreferences("source_42", Context.MODE_PRIVATE)
            .edit()
            .putInt("existing", 7)
            .commit()
        val registry = SourceRegistry()

        registry.replace(
            owner = "test",
            sources = listOf(FakeConfigurableSource(42L), FakeSource(43L)),
        )
        val provider = AndroidBackupSourcePreferenceProvider(context, registry)

        assertEquals(setOf("source_42"), provider.stores().keys)
        assertEquals(
            mapOf("existing" to BackupPreferenceValue.IntValue(7)),
            provider.stores().getValue("source_42").getAll(),
        )

        val store = provider.store("source_42")
        val absentSource = provider.store("source_99")

        assertNotNull(store)
        assertNotNull(absentSource)
        store!!.writeAll(
            mapOf(
                "new" to BackupPreferenceValue.StringValue("value"),
                "private" to BackupPreferenceValue.StringValue("secret"),
            ),
        )
        assertEquals(
            mapOf(
                "existing" to BackupPreferenceValue.IntValue(7),
                "new" to BackupPreferenceValue.StringValue("value"),
                "private" to BackupPreferenceValue.StringValue("secret"),
            ),
            store.getAll(),
        )
        absentSource!!.writeAll(mapOf("future" to BackupPreferenceValue.BooleanValue(true)))
        assertTrue(
            context
                .getSharedPreferences("source_99", Context.MODE_PRIVATE)
                .getBoolean("future", false),
        )
        assertNull(provider.store("../escape"))
        assertNull(provider.store("source_abc"))
        assertNull(provider.store("extension_repos"))
        assertNull(provider.store("preferences"))
    }

    private class FakeConfigurableSource(
        override val id: Long,
    ) : ConfigurableSource,
        Source by FakeSource(id) {
        override fun setupPreferenceScreen(screen: PreferenceScreen) = Unit

        override fun getSourcePreferences() = throw UnsupportedOperationException("unused")
    }

    private open class FakeSource(
        override val id: Long,
    ) : Source {
        override val name: String = "Fake $id"
        override val supportsLatest: Boolean = true

        override fun getFilterList(): FilterList = FilterList()

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getMangaDetails(manga: SManga): SManga = manga

        override suspend fun getChapterList(manga: SManga): List<SChapter> = emptyList()

        override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()
    }
}
