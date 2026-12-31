package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/** A category has another number on each phone, and the settings name it by that number. */
@OptIn(ExperimentalCoroutinesApi::class)
class CategoryNumbersRestoreTest {
    @Test
    fun `restored settings name the same categories on another phone`() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val bytes = ByteArrayOutputStream()

            onPhone(dispatcher, categories = listOf("Reading", "Later")) { library ->
                val settings =
                    InMemoryBackupPreferenceStore(
                        mapOf(
                            UPDATE to setOf(DEFAULT, library.numberOf("Later"), DELETED).stored(),
                            DEFAULT_CATEGORY to
                                BackupPreferenceValue.IntValue(library.numberOf("Reading").toInt()),
                        ),
                    )

                val result =
                    LibraryBackup(library = library, ioDispatcher = dispatcher, preferenceStore = settings)
                        .write(bytes)

                assertTrue(result.isSuccess)
            }

            onPhone(dispatcher, categories = listOf("Mine", "Other", "Later")) { library ->
                val own = setOf(library.numberOf("Mine")).stored()
                val settings = InMemoryBackupPreferenceStore(mapOf(DOWNLOAD to own))

                val result =
                    LibraryBackup(library = library, ioDispatcher = dispatcher, preferenceStore = settings)
                        .restoreWithReport(ByteArrayInputStream(bytes.toByteArray()))

                assertTrue(result.isSuccess)

                val restored = settings.getAll()

                assertEquals(setOf(DEFAULT, library.numberOf("Later")).stored(), restored[UPDATE])
                assertEquals(
                    BackupPreferenceValue.IntValue(library.numberOf("Reading").toInt()),
                    restored[DEFAULT_CATEGORY],
                )
                assertEquals(own, restored[DOWNLOAD], "a setting the backup does not carry")
            }
        }

    @Test
    fun `a default category that is gone falls back and the choices that are no category stay`() {
        val store =
            InMemoryBackupPreferenceStore(mapOf(DEFAULT_CATEGORY to BackupPreferenceValue.IntValue(DELETED.toInt())))

        CategoryPreferences(store).renumber(ids = mapOf(1L to 2L))

        assertEquals(emptyMap<String, BackupPreferenceValue>(), store.getAll())

        val asked = mapOf(DEFAULT_CATEGORY to BackupPreferenceValue.IntValue(-1))

        store.writeAll(asked)
        CategoryPreferences(store).renumber(ids = mapOf(1L to 2L))

        assertEquals(asked, store.getAll())
    }

    @Test
    fun `the hidden categories and the one the library opens on follow their numbers`() {
        val store =
            InMemoryBackupPreferenceStore(
                mapOf(HIDDEN to setOf("7", DELETED).stored(), OPENING to BackupPreferenceValue.IntValue(7)),
            )

        CategoryPreferences(store).renumber(ids = mapOf(7L to 8L))

        assertEquals(
            mapOf(HIDDEN to setOf("8").stored(), OPENING to BackupPreferenceValue.IntValue(8)),
            store.getAll(),
        )

        CategoryPreferences(store).renumber(ids = mapOf(1L to 2L))

        assertEquals(mapOf(HIDDEN to emptySet<String>().stored()), store.getAll())
    }

    @Test
    fun `the layout of each category follows its number`() {
        val described = "Category(category=LibraryCategory(id=8, name=7))"
        val store =
            InMemoryBackupPreferenceStore(
                mapOf(LAYOUTS to layouts("category:0", "category:7", described, "category:9", "7", "9", "3:Reading")),
            )

        CategoryPreferences(store).renumber(ids = mapOf(7L to 8L, 8L to 7L))

        assertEquals(
            layouts("category:0", "category:8", "Category(category=LibraryCategory(id=7, name=7))", "8", "3:Reading"),
            store.getAll()[LAYOUTS],
        )
    }

    private fun layouts(vararg keys: String) =
        BackupPreferenceValue.StringValue(keys.joinToString("$NEW_LINE") { key -> "$key${TAB}2" })

    private suspend fun onPhone(
        dispatcher: CoroutineDispatcher,
        categories: List<String>,
        use: suspend (LibraryRepository) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val library = LibraryRepository(TachiDatabase(driver), dispatcher)
            val records =
                categories.mapIndexed { index, name ->
                    CategoryRecord(name = name, kind = MediaKind.MANGA, order = index)
                }

            library.restore(LibraryState(categories = records))
            use(library)
        }
    }

    private suspend fun LibraryRepository.numberOf(name: String): String =
        categoryIds().getValue(CategoryKey(kind = MediaKind.MANGA, name = name)).toString()

    private fun Set<String>.stored() = BackupPreferenceValue.StringSetValue(this)

    private companion object {
        const val UPDATE = "library_update_categories"
        const val DOWNLOAD = "download_new_categories"
        const val TAB = '\t'
        const val NEW_LINE = '\n'
        const val LAYOUTS = "library_category_layouts"
        const val DEFAULT_CATEGORY = "default_category"
        const val HIDDEN = "hidden_library_categories"
        const val OPENING = "library_opening_category"

        /** J2K's number for "no category". */
        const val DEFAULT = "0"
        const val DELETED = "77"
    }
}
