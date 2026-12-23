package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibrarySmartMerge
import eu.kanade.tachiyomi.domain.library.LibrarySmartMergeSettings
import eu.kanade.tachiyomi.domain.library.applySmartMerge
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

// Enough works that the ones read chapter by chapter do not fit in one statement.
private const val WORKS = 2_000
private const val SEED = 42

private val NUMBERS = listOf(null, -1.0, 0.0, -0.0, 1.0, 1.5, 2.0, 0.3, 0.1 + 0.2)
private val SCANLATORS = listOf(null, "", "A", "B", "A & B", "C")
private val EXCLUDED = listOf(null, null, null, "", "A", "B & C")
private val PRIORITIES = listOf(null, "B", "C & A")
private val COLORS = listOf(0, 0xFFE53935.toInt(), 0xFF43A047.toInt())

/**
 * The database counts most works' chapters; this counts them all from the stored chapters, as the library did when
 * it read them, and both must agree for every entry.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryChapterCountsTest {
    @Test
    fun `counts match those of the stored chapters with every option on and off`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seed(driver = driver, database = database, random = Random(SEED))
                val library = LibraryRepository(database, dispatcher)

                for (includeSubcategories in listOf(false, true)) {
                    val entries = library.getLibraryEntries(includeSubcategories)
                    val stored = storedChapters(library = library, entries = entries)

                    assertTrue(entries.distinctBy { entry -> entry.key }.count { isReadByChapter(it, stored) } > 900)

                    for (isEnabledGlobally in listOf(false, true)) {
                        val settings = LibrarySmartMergeSettings(isEnabledGlobally = isEnabledGlobally)

                        entries.forEach { entry ->
                            assertSameCounts(
                                entry = entry.applySmartMerge(settings),
                                chapters = stored.getValue(entry.key.path),
                                isEnabledGlobally = isEnabledGlobally,
                            )
                        }
                    }
                }
            }
        }

    private suspend fun storedChapters(
        library: LibraryRepository,
        entries: List<LibraryEntry>,
    ): Map<String, List<Chapter>> =
        entries
            .map { entry -> entry.key }
            .distinct()
            .associate { key -> key.path to checkNotNull(library.getWork(key)).chapters }

    private fun isReadByChapter(
        entry: LibraryEntry,
        stored: Map<String, List<Chapter>>,
    ): Boolean {
        val numbers =
            stored
                .getValue(entry.key.path)
                .filterNot { chapter -> chapter.isBlacklisted }
                .mapNotNull { chapter -> chapter.chapterNumber?.takeIf { number -> number >= 0.0 } }

        return !entry.details.filteredScanlators.isNullOrBlank() || numbers.distinct().size < numbers.size
    }

    private fun assertSameCounts(
        entry: LibraryEntry,
        chapters: List<Chapter>,
        isEnabledGlobally: Boolean,
    ) {
        val kept =
            LibrarySmartMerge.chapters(
                chapters = chapters,
                filteredScanlators = entry.details.filteredScanlators,
                scanlatorPriority = entry.details.scanlatorPriority,
                isSmartMergeEnabled = LibrarySmartMerge.isEnabled(entry.details.smartMergeMode, isEnabledGlobally),
            )
        val expected =
            listOf(
                kept.size,
                kept.count { chapter -> chapter.isRead },
                kept.count { chapter -> !chapter.isRead },
                kept.count { chapter -> chapter.isBookmarked },
                kept.filter { chapter -> chapter.isBookmarked }.map { chapter -> chapter.bookmarkColor }.toSet(),
                chapters.size,
                chapters.any { chapter -> chapter.isRead },
            )
        val actual =
            listOf(
                entry.totalChapters,
                entry.readCount,
                entry.unreadCount,
                entry.bookmarkCount,
                entry.chapters.shown.bookmarkColors,
                entry.chapters.listed,
                entry.details.activity.firstReadAt != null,
            )

        assertEquals(expected, actual, "${entry.key.path}, merge globally $isEnabledGlobally")
    }

    private fun seed(
        driver: JdbcSqliteDriver,
        database: TachiDatabase,
        random: Random,
    ) {
        val queries = database.libraryQueries

        queries.transaction {
            val parent = queries.insertCategoryRow(name = "Parent", kind = MediaKind.MANGA, order = 0L)
            val child = queries.insertCategoryRow(name = "Child", kind = MediaKind.MANGA, order = 1L)

            driver.execute(null, "UPDATE category SET parent_name = 'Parent' WHERE id = $child", 0)

            repeat(WORKS) { index ->
                val workId = queries.insertWorkRow(WorkSeed(path = "/w$index", title = "Work $index"))

                queries.attachCategory(workId = workId, categoryId = if (index % 2 == 0) parent else child)
                queries.insertHistoryRow(workId = workId, chapterPath = "/c0", lastRead = 1L + index)
                driver.execute(
                    null,
                    "UPDATE work SET filtered_scanlators = ?, scanlator_priority = ?, smart_merge_mode = ? " +
                        "WHERE id = $workId",
                    3,
                ) {
                    bindString(0, EXCLUDED.random(random))
                    bindString(1, PRIORITIES.random(random))
                    bindLong(2, random.nextInt(3).toLong())
                }

                // Half the works number each chapter once, so the database counts them unless one excludes a group.
                seedChapters(driver = driver, workId = workId, isRepeating = index % 2 == 0, random = random)
            }
        }
    }

    private fun seedChapters(
        driver: JdbcSqliteDriver,
        workId: Long,
        isRepeating: Boolean,
        random: Random,
    ) {
        repeat(random.nextInt(12)) { chapter ->
            val number = if (isRepeating) NUMBERS.random(random) else chapter.toDouble()

            driver.execute(
                null,
                "INSERT INTO chapter(work_id, path, title, source_order, position, read, bookmarked, scanlator, " +
                    "bookmark_color, blacklisted, date_fetch, chapter_number) " +
                    "VALUES($workId, '/c$chapter', 'c', ?, 0, ?, ?, ?, ?, ?, ?, ?)",
                8,
            ) {
                bindLong(0, random.nextInt(4).toLong())
                bindLong(1, random.nextInt(2).toLong())
                bindLong(2, random.nextInt(2).toLong())
                bindString(3, SCANLATORS.random(random))
                bindLong(4, COLORS.random(random).toLong())
                bindLong(5, if (random.nextInt(5) == 0) 1L else 0L)
                bindLong(6, random.nextInt(3).toLong())
                bindDouble(7, number)
            }
        }
    }
}
