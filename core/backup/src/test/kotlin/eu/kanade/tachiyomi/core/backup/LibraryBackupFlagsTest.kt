@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass", "LongMethod") // Flag matrices share the rich snapshot fixture.
class LibraryBackupFlagsTest {
    @Test
    fun `backup flags include only the selected sections and never plugin storage`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val appValues =
                mapOf(
                    "app" to BackupPreferenceValue.StringValue("value"),
                    "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("https://repo.test")),
                    "__PRIVATE_secret" to BackupPreferenceValue.StringValue("private"),
                )
            val sourceValues =
                mapOf(
                    "src" to BackupPreferenceValue.IntValue(4),
                    "__PRIVATE_source_secret" to BackupPreferenceValue.StringValue("source-private"),
                )
            val sourceProvider =
                SimpleSourcePreferenceProvider(
                    mapOf("source_10" to InMemoryBackupPreferenceStore(sourceValues)),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)

                library.restore(LibrarySeedFixtures.richState())
                database.libraryQueries.upsertPluginStorage(
                    plugin_id = "plugin-secret",
                    key = "token",
                    value_ = "do-not-export",
                    expires = 0L,
                )
                val backup =
                    LibraryBackup(
                        library = library,
                        ioDispatcher = dispatcher,
                        preferenceStore = InMemoryBackupPreferenceStore(appValues),
                        sourcePreferenceProvider = sourceProvider,
                        sourceNameProvider = BackupSourceNameProvider { id -> "Source $id" },
                    )

                val plain = writeAndDecode(backup, flags = 0)

                assertEquals(listOf(LibrarySeedFixtures.mainKey.path), plain.entries.map { it.url })
                assertEquals(listOf("Source 10"), plain.sources.map { it.name })
                assertTrue(plain.categories.isEmpty())
                assertTrue(plain.preferences.isEmpty())
                assertTrue(plain.sourcePreferences.isEmpty())
                val plainWork = plain.entries.single()

                assertEquals("Main work", plainWork.title)
                assertEquals("Author", plainWork.author)
                assertEquals(listOf("Action", "Drama"), plainWork.genre)
                assertTrue(plainWork.chapters.isEmpty())
                assertTrue(plainWork.categories.isEmpty())
                assertTrue(plainWork.history.isEmpty())
                assertTrue(plainWork.tracking.isEmpty())
                assertTrue(plainWork.highlights.isEmpty())
                assertNull(plainWork.customTitle)
                assertNull(plainWork.customGenre)
                assertNull(plainWork.customCover)
                assertEquals("Source 10", plain.sources.single().name)

                val readOnly = writeAndDecode(backup, flags = BackupConst.BACKUP_READ_MANGA)

                assertEquals(
                    setOf(LibrarySeedFixtures.mainKey.path, LibrarySeedFixtures.readKey.path),
                    readOnly.entries.map { it.url }.toSet(),
                )
                assertEquals("Source 11", readOnly.sources.first { it.sourceId == 11L }.name)

                val withCategory = writeAndDecode(backup, flags = BackupConst.BACKUP_CATEGORY)

                assertEquals(listOf("Reading"), withCategory.categories.map { it.name })
                assertEquals(listOf(2), withCategory.entries.single().categories)

                val withChapters = writeAndDecode(backup, flags = BackupConst.BACKUP_CHAPTER)
                val chapter =
                    withChapters.entries
                        .single()
                        .chapters
                        .single()
                val highlight =
                    withChapters.entries
                        .single()
                        .highlights
                        .single()

                assertEquals("/work/ch1", chapter.url)
                assertEquals("Chapter 1", chapter.name)
                assertEquals("Group", chapter.scanlator)
                assertTrue(chapter.read)
                assertTrue(chapter.bookmarked)
                assertEquals(3, chapter.position)
                assertEquals(1, chapter.sourceOrder)
                assertEquals(11, chapter.dateFetch)
                assertEquals(12, chapter.dateUpload)
                assertEquals(1.5f, chapter.chapterNumber)
                assertEquals(5, chapter.pagesLeft)
                assertEquals(4, chapter.bookmarkColor)
                assertTrue(chapter.blacklisted)
                assertEquals("/work/ch1", highlight.chapterUrl)
                assertEquals(1, highlight.start)
                assertEquals(4, highlight.end)
                assertEquals("highlight text", highlight.text)
                assertEquals(2, highlight.color)
                assertEquals("highlight note", highlight.note)
                assertEquals(50, highlight.dateCreated)
                assertTrue(
                    withChapters.entries
                        .single()
                        .history
                        .isEmpty(),
                )

                val withHistory = writeAndDecode(backup, flags = BackupConst.BACKUP_HISTORY)
                val history =
                    withHistory.entries
                        .single()
                        .history
                        .single()

                assertEquals("/work/ch1", history.url)
                assertEquals(100, history.lastRead)
                assertEquals(30, history.readDuration)
                assertTrue(
                    withHistory.entries
                        .single()
                        .chapters
                        .isEmpty(),
                )

                val withTracking = writeAndDecode(backup, flags = BackupConst.BACKUP_TRACK)
                val track =
                    withTracking.entries
                        .single()
                        .tracking
                        .single()

                assertEquals(1, track.syncId)
                assertEquals(2, track.libraryId)
                assertEquals(0, track.mediaIdInt)
                assertEquals(99, track.mediaId)
                assertEquals("https://track.example.test", track.trackingUrl)
                assertEquals("Tracked", track.title)
                assertEquals(2.5f, track.lastChapterRead)
                assertEquals(10, track.totalChapters)
                assertEquals(8.5f, track.score)
                assertEquals(1, track.status)
                assertEquals(30, track.startedReadingDate)
                assertEquals(40, track.finishedReadingDate)
                assertTrue(track.isPrivate)

                val withCustom = writeAndDecode(backup, flags = BackupConst.BACKUP_CUSTOM_INFO)
                val customWork = withCustom.entries.single()

                assertEquals("Custom title", customWork.customTitle)
                assertEquals("Custom author", customWork.customAuthor)
                assertEquals("Custom artist", customWork.customArtist)
                assertEquals("Custom description", customWork.customDescription)
                assertEquals(listOf("Custom genre"), customWork.customGenre)
                assertEquals(2, customWork.customStatus)
                assertTrue(customWork.customCover!!.contentEquals(LibrarySeedFixtures.cover))
                assertTrue(customWork.customGenresOverridden == true)

                val withAppPrefs = writeAndDecode(backup, flags = BackupConst.BACKUP_APP_PREFS)

                assertEquals(setOf("app"), withAppPrefs.preferences.map { it.key }.toSet())
                assertTrue(withAppPrefs.sourcePreferences.isEmpty())

                val withRepos = writeAndDecode(backup, flags = BackupConst.BACKUP_EXTENSION_REPOS)

                assertEquals(setOf("extension_repos"), withRepos.preferences.map { it.key }.toSet())

                val withSourcePrefs = writeAndDecode(backup, flags = BackupConst.BACKUP_SOURCE_PREFS)

                assertEquals(
                    setOf("src"),
                    withSourcePrefs.sourcePreferences
                        .single()
                        .prefs
                        .map { it.key }
                        .toSet(),
                )
                assertTrue(withSourcePrefs.preferences.isEmpty())

                val withPrivate =
                    writeAndDecode(
                        backup,
                        flags =
                            BackupConst.BACKUP_APP_PREFS or
                                BackupConst.BACKUP_SOURCE_PREFS or
                                BackupConst.BACKUP_PRIVATE_PREFS,
                    )

                assertEquals(
                    setOf("app", "__PRIVATE_secret"),
                    withPrivate.preferences.map { it.key }.toSet(),
                )
                assertEquals(
                    setOf("src", "__PRIVATE_source_secret"),
                    withPrivate.sourcePreferences
                        .single()
                        .prefs
                        .map { it.key }
                        .toSet(),
                )

                val all = writeAndDecode(backup, flags = BackupConst.BACKUP_ALL)
                val allWork = all.entries.single()

                assertEquals(1, all.entries.size)
                assertEquals(listOf("Reading"), all.categories.map { it.name })
                assertEquals(listOf(2), allWork.categories)
                assertEquals(1, allWork.chapters.size)
                assertEquals(1, allWork.history.size)
                assertEquals(1, allWork.tracking.size)
                assertEquals(1, allWork.highlights.size)
                assertEquals(1, allWork.mergedMembers.size)
                assertEquals("Custom title", allWork.customTitle)
                assertEquals("Main work", allWork.title)
                assertEquals("Author", allWork.author)
                assertEquals("Artist", allWork.artist)
                assertEquals("Description", allWork.description)
                assertEquals(listOf("Action", "Drama"), allWork.genre)
                assertEquals(2, allWork.status)
                assertEquals("https://example.test/cover", allWork.thumbnailUrl)
                assertEquals(1234, allWork.dateAdded)
                assertEquals(5, allWork.viewer)
                assertEquals(5, allWork.viewerFlags)
                assertTrue(allWork.favorite)
                assertEquals(4, allWork.chapterFlags)
                assertEquals(3, allWork.updateStrategy)
                assertEquals(listOf("Group"), allWork.excludedScanlators)
                assertEquals("""{"m":1}""", allWork.memo)
                assertEquals(listOf("Group"), allWork.scanlatorPriority)
                assertEquals(2, allWork.smartMergeMode)
                assertEquals(1, allWork.preferredTracker)
                assertEquals(0, allWork.contentType)
                assertTrue(allWork.contentTypeLocked)
                assertEquals(1, all.sourcePreferences.size)

                val allCategory = all.categories.single()

                assertEquals(2, allCategory.order)
                assertEquals(3, allCategory.flags)
                assertEquals('a', allCategory.mangaSort)
                assertEquals(1, allCategory.trackerStatus)
                assertEquals(24, allCategory.updateInterval)
                assertEquals(100, allCategory.dateAdded)
                assertEquals(200, allCategory.dateModified)
                assertEquals(0, allCategory.contentType)

                val allMember = allWork.mergedMembers.single()

                assertEquals(20L, allMember.source)
                assertEquals("/member", allMember.url)
                assertEquals("Member title", allMember.title)
                assertEquals("https://example.test/member", allMember.thumbnailUrl)
                assertEquals(2, allMember.priority)
                assertTrue(allMember.isInfoManga)
                assertFalse(allMember.getChapterUpdates)

                val raw =
                    GZIPInputStream(ByteArrayInputStream(encodeToGzip(backup, BackupConst.BACKUP_ALL)))
                        .use { stream -> stream.readBytes() }
                        .toString(Charsets.ISO_8859_1)

                assertFalse(raw.contains("plugin-secret"))
                assertFalse(raw.contains("do-not-export"))
            }
        }

    @Test
    fun `restore flags keep library and categories separate`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val payloadBytes = payloadBytes(dispatcher)
            val beforeTarget = targetState()

            val none =
                restoreScenario(
                    payloadBytes = payloadBytes,
                    flags = 0,
                    dispatcher = dispatcher,
                    beforeTarget = beforeTarget,
                )

            assertEquals(beforeTarget, none.snapshot)
            assertEquals(0, none.report.restoredWorks)
            assertEquals(0, none.report.restoredCategories)
            assertEquals(0, none.report.restoredChapters)
            assertEquals(0, none.report.restoredHistoryEntries)
            assertEquals(0, none.report.restoredTracks)
            assertEquals(0, none.report.restoredHighlights)
            assertEquals(0, none.report.restoredMergedMembers)
            assertTrue(none.report.ignored.isEmpty())

            val categoryOnly =
                restoreScenario(
                    payloadBytes = payloadBytes,
                    flags = BackupConst.RESTORE_CATEGORY,
                    dispatcher = dispatcher,
                    beforeTarget = beforeTarget,
                )

            assertEquals(
                setOf("Old", "Reading"),
                categoryOnly.snapshot.categories
                    .map { it.name }
                    .toSet(),
            )
            assertEquals(beforeTarget.works, categoryOnly.snapshot.works)
            assertEquals(0, categoryOnly.report.restoredWorks)
            assertEquals(1, categoryOnly.report.restoredCategories)
            assertEquals(0, categoryOnly.report.restoredChapters)

            val libraryOnly =
                restoreScenario(
                    payloadBytes = payloadBytes,
                    flags = BackupConst.RESTORE_LIBRARY,
                    dispatcher = dispatcher,
                    beforeTarget = beforeTarget,
                )

            assertEquals(listOf("Old"), libraryOnly.snapshot.categories.map { it.name })
            assertEquals(1, libraryOnly.report.restoredWorks)
            assertEquals(0, libraryOnly.report.restoredCategories)
            assertEquals(1, libraryOnly.report.restoredChapters)
            assertEquals(1, libraryOnly.report.restoredHistoryEntries)
            assertEquals(1, libraryOnly.report.restoredTracks)
            assertEquals(1, libraryOnly.report.restoredHighlights)
            assertEquals(1, libraryOnly.report.restoredMergedMembers)
            val restoredMain = libraryOnly.snapshot.works.first { it.work.key == LibrarySeedFixtures.mainKey }
            val restoredMember = libraryOnly.snapshot.works.first { it.work.key == LibrarySeedFixtures.memberKey }

            assertTrue(restoredMain.categoryKeys.isEmpty())
            assertEquals("Main work", restoredMain.work.title)
            assertFalse(restoredMember.work.isFavorite)
            assertEquals("/member", restoredMember.work.key.path)

            val both =
                restoreScenario(
                    payloadBytes = payloadBytes,
                    flags = BackupConst.RESTORE_LIBRARY or BackupConst.RESTORE_CATEGORY,
                    dispatcher = dispatcher,
                    beforeTarget = beforeTarget,
                )

            assertEquals(
                setOf("Old", "Reading"),
                both.snapshot.categories
                    .map { it.name }
                    .toSet(),
            )
            assertEquals(1, both.report.restoredCategories)
            val bothMain = both.snapshot.works.first { it.work.key == LibrarySeedFixtures.mainKey }

            assertEquals(listOf(LibrarySeedFixtures.categoryKey), bothMain.categoryKeys)
            assertTrue(both.snapshot.works.any { it.work.key == WorkKey(99L, "/keep") })
        }

    @Test
    fun `restored categories and merged members keep existing data and update references`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val targetBefore =
                LibraryState(
                    works =
                        listOf(
                            WorkRecord(
                                work =
                                    Work(
                                        key = LibrarySeedFixtures.memberKey,
                                        title = "Existing member",
                                        kind = MediaKind.MANGA,
                                        isFavorite = false,
                                    ),
                                metadata =
                                    WorkMetadata(
                                        thumbnailUrl = "https://example.test/existing",
                                    ),
                            ),
                        ),
                )
            val payload =
                LegacyBackup(
                    categories =
                        listOf(
                            LegacyCategory(
                                name = "Reading",
                                order = 2,
                                flags = 1,
                                contentType = 0,
                            ),
                            LegacyCategory(
                                name = "Child",
                                order = 3,
                                parentName = "Reading",
                                contentType = 0,
                            ),
                        ),
                    entries =
                        listOf(
                            LegacyWork(
                                source = 10,
                                url = "/work",
                                title = "Main",
                                categories = listOf(2),
                                chapters = listOf(LegacyChapter(url = "/work/ch1", name = "Chapter 1")),
                                mergedMembers =
                                    listOf(
                                        LegacyMergedMember(
                                            source = 20,
                                            url = "/member",
                                            priority = 7,
                                            isInfoManga = true,
                                            getChapterUpdates = false,
                                        ),
                                    ),
                                contentType = 0,
                            ),
                        ),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                library.restore(targetBefore)
                val report = backup.restoreWithReport(BackupFixtures.stream(payload)).getOrThrow()
                val snapshot = library.fullSnapshot()
                val category = snapshot.categories.first { it.name == "Reading" }
                val child = snapshot.categories.first { it.name == "Child" }
                val main = snapshot.works.first { it.work.key == LibrarySeedFixtures.mainKey }
                val member = snapshot.works.first { it.work.key == LibrarySeedFixtures.memberKey }
                val link = main.mergedMembers.single()

                assertEquals(1, report.restoredWorks)
                assertEquals(2, report.restoredCategories)
                assertEquals(1, report.restoredMergedMembers)
                assertTrue(report.ignored.isEmpty())
                assertEquals(null, category.parentName)
                assertEquals("Reading", child.parentName)
                assertEquals(listOf(LibrarySeedFixtures.categoryKey), main.categoryKeys)
                assertEquals("Existing member", member.work.title)
                assertEquals("https://example.test/existing", member.metadata.thumbnailUrl)
                assertEquals(MediaKind.MANGA, member.work.kind)
                assertEquals(7, link.priority)
                assertTrue(link.isInfo)
                assertFalse(link.getChapterUpdates)
                assertEquals("Existing member", link.title)

                val second = backup.restoreWithReport(BackupFixtures.stream(payload)).getOrThrow()

                assertTrue(second.ignored.isEmpty())
                assertEquals(snapshot, library.fullSnapshot())
            }
        }

    @Test
    fun `invalid merged members and highlights are reported while valid ones still restore`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val payload =
                LegacyBackup(
                    entries =
                        listOf(
                            LegacyWork(
                                source = 30,
                                url = "/merge",
                                title = "Merge",
                                chapters = listOf(LegacyChapter(url = "/merge/ch1", name = "Chapter 1")),
                                highlights =
                                    listOf(
                                        LegacyHighlight(
                                            chapterUrl = "/merge/ch1",
                                            start = 1,
                                            end = 3,
                                            text = "valid",
                                        ),
                                        LegacyHighlight(
                                            chapterUrl = "/merge/ch1",
                                            start = 5,
                                            end = 2,
                                            text = "invalid",
                                        ),
                                        LegacyHighlight(
                                            chapterUrl = "/missing",
                                            start = 0,
                                            end = 1,
                                            text = "missing chapter",
                                        ),
                                    ),
                                mergedMembers =
                                    listOf(
                                        LegacyMergedMember(source = 30, url = "/merge", title = "Self"),
                                        LegacyMergedMember(
                                            source = 40,
                                            url = "/member",
                                            title = "Member",
                                            priority = 1,
                                        ),
                                        LegacyMergedMember(
                                            source = 40,
                                            url = "/member",
                                            title = "Duplicate",
                                            priority = 2,
                                        ),
                                    ),
                                contentType = 0,
                            ),
                        ),
                )
            val mergeKey = WorkKey(30L, "/merge")
            val memberKey = WorkKey(40L, "/member")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val backup = LibraryBackup(library, dispatcher)
                val report = backup.restoreWithReport(BackupFixtures.stream(payload)).getOrThrow()
                val snapshot = library.fullSnapshot()
                val merge = snapshot.works.first { it.work.key == mergeKey }
                val member = snapshot.works.first { it.work.key == memberKey }

                assertEquals(1, report.restoredWorks)
                assertEquals(1, report.restoredHighlights)
                assertEquals(1, report.restoredMergedMembers)
                assertEquals(1, merge.highlights.size)
                assertEquals("valid", merge.highlights.single().text)
                assertEquals("Member", member.work.title)
                assertFalse(member.work.isFavorite)
                assertEquals(MediaKind.MANGA, member.work.kind)
                assertEquals(1, merge.mergedMembers.single().priority)
                assertEquals(memberKey, merge.mergedMembers.single().memberKey)
                assertEquals(4, report.ignored.size)
                assertTrue(
                    report.ignored.any { issue ->
                        issue.location == "work 30:/merge highlight /merge/ch1" &&
                            issue.reason == "invalid highlight range"
                    },
                )
                assertTrue(
                    report.ignored.any { issue ->
                        issue.location == "work 30:/merge" &&
                            issue.reason == "missing chapter /missing for highlight"
                    },
                )
                assertTrue(
                    report.ignored.any { issue ->
                        issue.reason == "self merged member 30:/merge"
                    },
                )
                assertTrue(
                    report.ignored.any { issue ->
                        issue.reason == "duplicate merged member" &&
                            issue.location == "work 30:/merge merged member 40:/member"
                    },
                )

                val repeated = backup.restoreWithReport(BackupFixtures.stream(payload)).getOrThrow()

                assertEquals(report.ignored.size, repeated.ignored.size)
                assertEquals(snapshot, library.fullSnapshot())
            }
        }

    @Test
    fun `novel contentType and lock survive export and restore`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val key = WorkKey(60L, "/novel")
            val state =
                LibraryState(
                    works =
                        listOf(
                            WorkRecord(
                                work =
                                    Work(
                                        key = key,
                                        title = "Novel",
                                        kind = MediaKind.NOVEL,
                                        isFavorite = true,
                                    ),
                                metadata = WorkMetadata(isContentTypeLocked = true),
                                chapters =
                                    listOf(
                                        Chapter(
                                            path = "/novel/ch1",
                                            title = "Chapter 1",
                                            sourceOrder = 1,
                                            position = ReadingPosition.Text(300),
                                            isRead = true,
                                            isBookmarked = false,
                                        ),
                                    ),
                            ),
                        ),
                )
            val output = ByteArrayOutputStream()

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                library.restore(state)
                assertTrue(backup.write(output, flags = BackupConst.BACKUP_ALL).isSuccess)
            }

            val exported = decode(output.toByteArray()).entries.single()

            assertEquals(1, exported.contentType)
            assertTrue(exported.contentTypeLocked)
            assertEquals(300, exported.chapters.single().position)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                assertTrue(backup.restore(ByteArrayInputStream(output.toByteArray())).isSuccess)
                val restored = library.fullSnapshot().works.single()

                assertEquals(MediaKind.NOVEL, restored.work.kind)
                assertTrue(restored.metadata.isContentTypeLocked)
                assertEquals(ReadingPosition.Text(300), restored.chapters.single().position)
            }
        }

    private suspend fun payloadBytes(dispatcher: CoroutineDispatcher): ByteArray {
        val output = ByteArrayOutputStream()

        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val library = LibraryRepository(TachiDatabase(driver), dispatcher)
            val backup = LibraryBackup(library, dispatcher)

            library.restore(LibrarySeedFixtures.richState())
            assertTrue(backup.write(output, flags = BackupConst.BACKUP_ALL).isSuccess)
        }

        return output.toByteArray()
    }

    private suspend fun restoreScenario(
        payloadBytes: ByteArray,
        flags: Int,
        dispatcher: CoroutineDispatcher,
        beforeTarget: LibraryState,
    ): ScenarioResult =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, dispatcher)
            val backup = LibraryBackup(library, dispatcher)

            library.restore(beforeTarget)
            val report = backup.restoreWithReport(ByteArrayInputStream(payloadBytes), flags = flags).getOrThrow()

            ScenarioResult(snapshot = library.fullSnapshot(), report = report)
        }

    private fun targetState(): LibraryState =
        LibraryState(
            categories = listOf(CategoryRecord(name = "Old", kind = MediaKind.MANGA, order = 1)),
            works =
                listOf(
                    WorkRecord(
                        work =
                            Work(
                                key = WorkKey(99L, "/keep"),
                                title = "Keep",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                    ),
                ),
        )

    private suspend fun writeAndDecode(
        backup: LibraryBackup,
        flags: Int,
    ): LegacyBackup {
        val output = ByteArrayOutputStream()

        assertTrue(backup.write(output, flags = flags).isSuccess)

        return decode(output.toByteArray())
    }

    private suspend fun encodeToGzip(
        backup: LibraryBackup,
        flags: Int,
    ): ByteArray {
        val output = ByteArrayOutputStream()

        assertTrue(backup.write(output, flags = flags).isSuccess)

        return output.toByteArray()
    }

    private fun decode(bytes: ByteArray): LegacyBackup {
        val raw =
            GZIPInputStream(ByteArrayInputStream(bytes)).use { stream ->
                stream.readBytes()
            }

        return ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), raw)
    }

    private data class ScenarioResult(
        val snapshot: LibraryState,
        val report: BackupRestoreReport,
    )

    private class SimpleSourcePreferenceProvider(
        private val stores: Map<String, BackupPreferenceStore>,
    ) : BackupSourcePreferenceProvider {
        override fun stores(): Map<String, BackupPreferenceStore> = stores

        override fun store(sourceKey: String): BackupPreferenceStore? = stores[sourceKey]
    }
}
