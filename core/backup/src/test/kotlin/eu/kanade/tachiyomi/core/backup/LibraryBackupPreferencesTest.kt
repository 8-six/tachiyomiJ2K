@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass", "LongMethod") // Preference round-trip matrices share the store fixtures.
class LibraryBackupPreferencesTest {
    @Test
    fun `app and source preferences round trip every typed value in one batch per store`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val appValues =
                mapOf(
                    "flag" to BackupPreferenceValue.BooleanValue(true),
                    "integer" to BackupPreferenceValue.IntValue(42),
                    "long" to BackupPreferenceValue.LongValue(123_456_789_012L),
                    "float" to BackupPreferenceValue.FloatValue(1.5f),
                    "text" to BackupPreferenceValue.StringValue("hello"),
                    "set" to BackupPreferenceValue.StringSetValue(setOf("a", "b")),
                    "library_sorting_mode" to BackupPreferenceValue.IntValue(5),
                    "extension_installer" to BackupPreferenceValue.IntValue(2),
                )
            val sourceValues =
                mapOf(
                    "visible" to BackupPreferenceValue.IntValue(3),
                    "source_text" to BackupPreferenceValue.StringValue("source"),
                )
            val appStore = RecordingPreferenceStore(appValues)
            val sourceStore = RecordingPreferenceStore(sourceValues)
            val provider = FakeSourcePreferenceProvider(mutableMapOf("source_1" to sourceStore))
            val output = ByteArrayOutputStream()

            val writeFlags = BackupConst.BACKUP_APP_PREFS or BackupConst.BACKUP_SOURCE_PREFS

            withBackup(appStore, provider, dispatcher) { backup ->
                val written = backup.write(output, flags = writeFlags)

                assertTrue(written.isSuccess)
            }

            val exportedBytes = output.toByteArray()

            assertEquals(0x1F, exportedBytes[0].toInt() and 0xFF)
            assertEquals(0x8B, exportedBytes[1].toInt() and 0xFF)
            val exported = decode(exportedBytes)
            val exportedApp = exported.preferences.associate { it.key to it.value }

            assertEquals(appValues.size, exportedApp.size)
            assertEquals(
                LegacyPreferenceValue.StringValue("DATE_ADDED,ASCENDING"),
                exportedApp["library_sorting_mode"],
            )
            assertEquals(LegacyPreferenceValue.IntValue(2), exportedApp["extension_installer"])
            assertEquals(LegacyPreferenceValue.StringSetValue(listOf("a", "b")), exportedApp["set"])
            val exportedSource =
                exported.sourcePreferences
                    .single()
                    .prefs
                    .associate { it.key to it.value }

            assertEquals(LegacyPreferenceValue.IntValue(3), exportedSource["visible"])
            assertEquals(LegacyPreferenceValue.StringValue("source"), exportedSource["source_text"])

            val targetApp = RecordingPreferenceStore()
            val targetSource = RecordingPreferenceStore()
            val targetProvider = FakeSourcePreferenceProvider(mutableMapOf("source_1" to targetSource))
            val report =
                withBackup(targetApp, targetProvider, dispatcher) { backup ->
                    backup.restoreOrThrow(
                        ByteArrayInputStream(exportedBytes),
                        flags = BackupConst.RESTORE_APP_PREFS or BackupConst.RESTORE_SOURCE_PREFS,
                    )
                }

            assertEquals(appValues, targetApp.values)
            assertEquals(sourceValues, targetSource.values)
            assertEquals(1, targetApp.writeAllCalls)
            assertEquals(appValues.keys, targetApp.writeHistory.single().keys)
            assertEquals(1, targetSource.writeAllCalls)
            assertEquals(sourceValues.keys, targetSource.writeHistory.single().keys)
            assertEquals(appValues.size, report.restoredPreferences)
            assertEquals(sourceValues.size, report.restoredSourcePreferences)
            assertEquals(0, report.restoredWorks)
            assertTrue(report.ignored.isEmpty())
        }

    @Test
    fun `preference conversions follow J2K LibrarySort installer and Mihon Long keys`() =
        runTest {
            assertEquals("ALPHABETICAL,ASCENDING", BackupPreferenceConversions.serializeLibrarySort(0))
            assertEquals("LAST_READ,ASCENDING", BackupPreferenceConversions.serializeLibrarySort(1))
            assertEquals("LATEST_CHAPTER,ASCENDING", BackupPreferenceConversions.serializeLibrarySort(2))
            assertEquals("UNREAD_COUNT,ASCENDING", BackupPreferenceConversions.serializeLibrarySort(3))
            assertEquals("TOTAL_CHAPTERS,ASCENDING", BackupPreferenceConversions.serializeLibrarySort(4))
            assertEquals("DATE_ADDED,ASCENDING", BackupPreferenceConversions.serializeLibrarySort(5))
            assertEquals("CHAPTER_FETCH_DATE,ASCENDING", BackupPreferenceConversions.serializeLibrarySort(6))
            assertEquals("ALPHABETICAL,ASCENDING", BackupPreferenceConversions.serializeLibrarySort(99))
            assertEquals(0, BackupPreferenceConversions.deserializeLibrarySort(""))
            assertEquals(0, BackupPreferenceConversions.deserializeLibrarySort("ALPHABETICAL,DESCENDING"))
            assertEquals(1, BackupPreferenceConversions.deserializeLibrarySort("LAST_READ,ASCENDING"))
            assertEquals(2, BackupPreferenceConversions.deserializeLibrarySort("LATEST_CHAPTER,ASCENDING"))
            assertEquals(2, BackupPreferenceConversions.deserializeLibrarySort("LAST_MANGA_UPDATE,ASCENDING"))
            assertEquals(3, BackupPreferenceConversions.deserializeLibrarySort("UNREAD_COUNT,ASCENDING"))
            assertEquals(4, BackupPreferenceConversions.deserializeLibrarySort("TOTAL_CHAPTERS,ASCENDING"))
            assertEquals(5, BackupPreferenceConversions.deserializeLibrarySort("DATE_ADDED,ASCENDING"))
            assertEquals(6, BackupPreferenceConversions.deserializeLibrarySort("CHAPTER_FETCH_DATE,ASCENDING"))
            assertEquals(0, BackupPreferenceConversions.deserializeLibrarySort("UNKNOWN,ASCENDING"))
            assertEquals(1, BackupPreferenceConversions.extensionInstallerValue("SHIZUKU"))
            assertEquals(2, BackupPreferenceConversions.extensionInstallerValue("PRIVATE"))
            assertEquals(0, BackupPreferenceConversions.extensionInstallerValue("PACKAGE_INSTALLER"))
            assertEquals(0, BackupPreferenceConversions.extensionInstallerValue("LEGACY"))
            assertEquals(0, BackupPreferenceConversions.extensionInstallerValue(""))

            assertEquals(
                BackupPreferenceValue.IntValue(1),
                BackupPreferenceConversions.convertIncomingPreference(
                    key = "library_sorting_mode",
                    incoming = BackupPreferenceValue.StringValue("LAST_READ,ASCENDING"),
                    existing = BackupPreferenceValue.IntValue(0),
                ),
            )
            assertEquals(
                BackupPreferenceValue.IntValue(2),
                BackupPreferenceConversions.convertIncomingPreference(
                    key = "extension_installer",
                    incoming = BackupPreferenceValue.StringValue("PRIVATE"),
                    existing = BackupPreferenceValue.IntValue(0),
                ),
            )
            assertEquals(
                BackupPreferenceValue.IntValue(7),
                BackupPreferenceConversions.convertIncomingPreference(
                    key = "default_chapter_filter_by_read",
                    incoming = BackupPreferenceValue.LongValue(7),
                    existing = BackupPreferenceValue.IntValue(1),
                ),
            )
            assertEquals(
                BackupPreferenceValue.IntValue(0),
                BackupPreferenceConversions.convertIncomingPreference(
                    key = "extension_installer",
                    incoming = BackupPreferenceValue.StringValue("OTHER"),
                    existing = null,
                ),
            )

            val dispatcher = StandardTestDispatcher(testScheduler)
            val backlogKeys =
                listOf(
                    "default_chapter_filter_by_read",
                    "default_chapter_filter_by_downloaded",
                    "default_chapter_filter_by_bookmarked",
                    "default_chapter_sort_by_source_or_number",
                    "default_chapter_sort_by_ascending_or_descending",
                )
            val payload =
                LegacyBackup(
                    preferences =
                        listOf(
                            LegacyPreference(
                                key = "library_sorting_mode",
                                value = LegacyPreferenceValue.StringValue("LATEST_CHAPTER,ASCENDING"),
                            ),
                        ) +
                            backlogKeys.map { key ->
                                LegacyPreference(key = key, value = LegacyPreferenceValue.LongValue(1L))
                            } +
                            LegacyPreference(
                                key = "extension_installer",
                                value = LegacyPreferenceValue.StringValue("SHIZUKU"),
                            ),
                )
            val store =
                RecordingPreferenceStore(
                    mapOf("library_sorting_mode" to BackupPreferenceValue.IntValue(0)),
                )
            val report =
                withBackup(store, sourceProvider = null, dispatcher = dispatcher) { backup ->
                    backup.restoreOrThrow(
                        BackupFixtures.stream(payload),
                        flags = BackupConst.RESTORE_APP_PREFS,
                    )
                }

            assertEquals(BackupPreferenceValue.IntValue(2), store.values["library_sorting_mode"])
            assertTrue(backlogKeys.all { key -> store.values[key] == BackupPreferenceValue.IntValue(1) })
            assertEquals(BackupPreferenceValue.IntValue(1), store.values["extension_installer"])
            assertEquals(7, report.restoredPreferences)
            assertTrue(report.ignored.isEmpty())
        }

    @Test
    fun `type mismatches and duplicate keys are reported and accepted values still write`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val initial =
                mapOf<String, BackupPreferenceValue>(
                    "mismatch" to BackupPreferenceValue.IntValue(1),
                    "number" to BackupPreferenceValue.LongValue(9L),
                    "extension_installer" to BackupPreferenceValue.BooleanValue(true),
                    "default_chapter_filter_by_read" to BackupPreferenceValue.BooleanValue(false),
                    "unsupported" to BackupPreferenceValue.Unsupported,
                )
            val payload =
                LegacyBackup(
                    preferences =
                        listOf(
                            LegacyPreference("mismatch", LegacyPreferenceValue.StringValue("incoming")),
                            LegacyPreference("number", LegacyPreferenceValue.IntValue(7)),
                            LegacyPreference("extension_installer", LegacyPreferenceValue.StringValue("SHIZUKU")),
                            LegacyPreference("default_chapter_filter_by_read", LegacyPreferenceValue.LongValue(2)),
                            LegacyPreference("unsupported", LegacyPreferenceValue.IntValue(3)),
                            LegacyPreference("accepted", LegacyPreferenceValue.BooleanValue(true)),
                            LegacyPreference("duplicate", LegacyPreferenceValue.BooleanValue(true)),
                            LegacyPreference("duplicate", LegacyPreferenceValue.BooleanValue(false)),
                            LegacyPreference("__PRIVATE_secret", LegacyPreferenceValue.StringValue("restored")),
                        ),
                )
            val store = RecordingPreferenceStore(initial)
            val report =
                withBackup(store, sourceProvider = null, dispatcher = dispatcher) { backup ->
                    backup.restoreOrThrow(
                        BackupFixtures.stream(payload),
                        flags = BackupConst.RESTORE_APP_PREFS,
                    )
                }

            assertEquals(1, store.writeAllCalls)
            assertEquals(3, report.restoredPreferences)
            assertEquals(
                setOf("accepted", "duplicate", "__PRIVATE_secret"),
                store.writeHistory.single().keys,
            )
            assertEquals(BackupPreferenceValue.BooleanValue(true), store.values["accepted"])
            assertEquals(BackupPreferenceValue.BooleanValue(true), store.values["duplicate"])
            assertEquals(BackupPreferenceValue.StringValue("restored"), store.values["__PRIVATE_secret"])
            assertEquals(initial, store.values - store.writeHistory.single().keys)
            assertEquals(6, report.ignored.size)
            assertEquals(
                5,
                report.ignored.count { it.reason == "preference type mismatch" },
            )
            val duplicate = report.ignored.single { it.reason == "duplicate preference key" }

            assertEquals("preference duplicate", duplicate.location)
            assertTrue(
                report.ignored
                    .filter { it.reason == "preference type mismatch" }
                    .map { it.location }
                    .containsAll(
                        listOf(
                            "preference mismatch",
                            "preference number",
                            "preference extension_installer",
                            "preference default_chapter_filter_by_read",
                            "preference unsupported",
                        ),
                    ),
            )
        }

    @Test
    fun `private keys only leave with the private flag and repo keys need their own flag`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val appValues =
                mapOf(
                    "public" to BackupPreferenceValue.StringValue("visible"),
                    "__PRIVATE_token" to BackupPreferenceValue.StringValue("secret"),
                    "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("https://repo.test")),
                    "extension_repo_metadata" to BackupPreferenceValue.StringValue("{}"),
                )
            val sourceValues =
                mapOf(
                    "visible" to BackupPreferenceValue.IntValue(3),
                    "__PRIVATE_source_token" to BackupPreferenceValue.StringValue("source-secret"),
                )
            val appStore = RecordingPreferenceStore(appValues)
            val sourceStore = RecordingPreferenceStore(sourceValues)
            val provider = FakeSourcePreferenceProvider(mutableMapOf("source_1" to sourceStore))

            val withoutPrivateAndRepos =
                export(
                    appStore = appStore,
                    provider = provider,
                    dispatcher = dispatcher,
                    flags = BackupConst.BACKUP_APP_PREFS or BackupConst.BACKUP_SOURCE_PREFS,
                )
            val plainApp = withoutPrivateAndRepos.preferences.associate { it.key to it.value }
            val plainSource =
                withoutPrivateAndRepos.sourcePreferences
                    .single()
                    .prefs
                    .associate { it.key to it.value }

            assertEquals(setOf("public"), plainApp.keys)
            assertEquals(setOf("visible"), plainSource.keys)

            val extensionOnly =
                export(
                    appStore = appStore,
                    provider = provider,
                    dispatcher = dispatcher,
                    flags = BackupConst.BACKUP_EXTENSION_REPOS,
                )

            assertEquals(
                setOf("extension_repos", "extension_repo_metadata"),
                extensionOnly.preferences.map { it.key }.toSet(),
            )
            assertTrue(extensionOnly.sourcePreferences.isEmpty())

            val appOnly =
                export(
                    appStore = appStore,
                    provider = provider,
                    dispatcher = dispatcher,
                    flags = BackupConst.BACKUP_APP_PREFS,
                )

            assertEquals(setOf("public"), appOnly.preferences.map { it.key }.toSet())
            assertTrue(appOnly.sourcePreferences.isEmpty())

            val withPrivate =
                export(
                    appStore = appStore,
                    provider = provider,
                    dispatcher = dispatcher,
                    flags =
                        BackupConst.BACKUP_APP_PREFS or
                            BackupConst.BACKUP_SOURCE_PREFS or
                            BackupConst.BACKUP_PRIVATE_PREFS or
                            BackupConst.BACKUP_EXTENSION_REPOS,
                )
            val privateApp = withPrivate.preferences.associate { it.key to it.value }
            val privateSource =
                withPrivate.sourcePreferences
                    .single()
                    .prefs
                    .associate { it.key to it.value }

            assertEquals(
                setOf("public", "__PRIVATE_token", "extension_repos", "extension_repo_metadata"),
                privateApp.keys,
            )
            assertEquals(setOf("visible", "__PRIVATE_source_token"), privateSource.keys)

            val sourcePrivateOnly =
                export(
                    appStore = appStore,
                    provider = provider,
                    dispatcher = dispatcher,
                    flags = BackupConst.BACKUP_SOURCE_PREFS or BackupConst.BACKUP_PRIVATE_PREFS,
                )

            assertTrue(sourcePrivateOnly.preferences.isEmpty())
            assertEquals(
                setOf("visible", "__PRIVATE_source_token"),
                sourcePrivateOnly.sourcePreferences
                    .single()
                    .prefs
                    .map { it.key }
                    .toSet(),
            )
        }

    @Test
    fun `restore flags control app repo and source preferences separately`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val payload =
                LegacyBackup(
                    preferences =
                        listOf(
                            LegacyPreference("app_key", LegacyPreferenceValue.StringValue("new-app")),
                            LegacyPreference("extension_repos", LegacyPreferenceValue.StringSetValue(listOf("new"))),
                            LegacyPreference(
                                "extension_repo_metadata",
                                LegacyPreferenceValue.StringValue("new-meta"),
                            ),
                        ),
                    sourcePreferences =
                        listOf(
                            LegacySourcePreferences(
                                sourceKey = "source_7",
                                prefs =
                                    listOf(
                                        LegacyPreference("source_key", LegacyPreferenceValue.IntValue(9)),
                                    ),
                            ),
                        ),
                )

            val initialAppStore =
                RecordingPreferenceStore(
                    mapOf(
                        "app_key" to BackupPreferenceValue.StringValue("old-app"),
                        "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("old")),
                        "extension_repo_metadata" to BackupPreferenceValue.StringValue("old-meta"),
                    ),
                )
            val appOnlyReport =
                withBackup(initialAppStore, sourceProvider = null, dispatcher = dispatcher) { backup ->
                    backup.restoreOrThrow(BackupFixtures.stream(payload), flags = BackupConst.RESTORE_APP_PREFS)
                }

            assertEquals(
                mapOf(
                    "app_key" to BackupPreferenceValue.StringValue("new-app"),
                    "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("old")),
                    "extension_repo_metadata" to BackupPreferenceValue.StringValue("old-meta"),
                ),
                initialAppStore.values,
            )
            assertEquals(setOf("app_key"), initialAppStore.writeHistory.single().keys)
            assertEquals(1, appOnlyReport.restoredPreferences)
            assertEquals(0, appOnlyReport.restoredSourcePreferences)

            val repoStore =
                RecordingPreferenceStore(
                    mapOf(
                        "app_key" to BackupPreferenceValue.StringValue("old-app"),
                        "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("old")),
                    ),
                )
            val repoReport =
                withBackup(repoStore, sourceProvider = null, dispatcher = dispatcher) { backup ->
                    backup.restoreOrThrow(
                        BackupFixtures.stream(payload),
                        flags = BackupConst.RESTORE_EXTENSION_REPOS,
                    )
                }

            assertEquals(
                mapOf(
                    "app_key" to BackupPreferenceValue.StringValue("old-app"),
                    "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("new")),
                    "extension_repo_metadata" to BackupPreferenceValue.StringValue("new-meta"),
                ),
                repoStore.values,
            )
            assertEquals(
                setOf("extension_repos", "extension_repo_metadata"),
                repoStore.writeHistory.single().keys,
            )
            assertEquals(2, repoReport.restoredPreferences)

            val batchStore =
                RecordingPreferenceStore(
                    mapOf(
                        "app_key" to BackupPreferenceValue.StringValue("old-app"),
                        "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("old")),
                    ),
                )
            val bothReport =
                withBackup(batchStore, sourceProvider = null, dispatcher = dispatcher) { backup ->
                    backup.restoreOrThrow(
                        BackupFixtures.stream(payload),
                        flags = BackupConst.RESTORE_APP_PREFS or BackupConst.RESTORE_EXTENSION_REPOS,
                    )
                }

            assertEquals(1, batchStore.writeAllCalls)
            assertEquals(3, bothReport.restoredPreferences)

            val sourceStore = RecordingPreferenceStore(mapOf("source_key" to BackupPreferenceValue.IntValue(1)))
            val sourceProvider = FakeSourcePreferenceProvider(mutableMapOf("source_7" to sourceStore))
            val sourceReport =
                withBackup(RecordingPreferenceStore(), sourceProvider, dispatcher) { backup ->
                    backup.restoreOrThrow(
                        BackupFixtures.stream(payload),
                        flags = BackupConst.RESTORE_SOURCE_PREFS,
                    )
                }

            assertEquals(mapOf("source_key" to BackupPreferenceValue.IntValue(9)), sourceStore.values)
            assertEquals(1, sourceStore.writeAllCalls)
            assertEquals(1, sourceReport.restoredSourcePreferences)
            assertEquals(0, sourceReport.restoredPreferences)

            val untouchedStore =
                RecordingPreferenceStore(
                    mapOf(
                        "app_key" to BackupPreferenceValue.StringValue("old-app"),
                        "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("old")),
                    ),
                )
            val untouchedSource = RecordingPreferenceStore(mapOf("source_key" to BackupPreferenceValue.IntValue(1)))
            val noneReport =
                withBackup(
                    untouchedStore,
                    FakeSourcePreferenceProvider(mutableMapOf("source_7" to untouchedSource)),
                    dispatcher,
                ) { backup ->
                    backup.restoreOrThrow(BackupFixtures.stream(payload), flags = 0)
                }

            assertEquals(0, untouchedStore.writeAllCalls)
            assertEquals(0, untouchedSource.writeAllCalls)
            assertEquals(0, noneReport.restoredPreferences)
            assertEquals(0, noneReport.restoredSourcePreferences)
        }

    @Test
    fun `source preference keys are isolated and invalid or unknown stores are reported`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val knownStore = RecordingPreferenceStore(mapOf("key" to BackupPreferenceValue.IntValue(1)))
            val provider = FakeSourcePreferenceProvider(mutableMapOf("source_11" to knownStore))
            val payload =
                LegacyBackup(
                    sourcePreferences =
                        listOf(
                            LegacySourcePreferences(
                                sourceKey = "source_11",
                                prefs =
                                    listOf(
                                        LegacyPreference("key", LegacyPreferenceValue.IntValue(2)),
                                        LegacyPreference("dup", LegacyPreferenceValue.BooleanValue(true)),
                                        LegacyPreference("dup", LegacyPreferenceValue.BooleanValue(false)),
                                    ),
                            ),
                            LegacySourcePreferences(
                                sourceKey = "source_99",
                                prefs = listOf(LegacyPreference("key", LegacyPreferenceValue.IntValue(3))),
                            ),
                            LegacySourcePreferences(
                                sourceKey = "../escape",
                                prefs = listOf(LegacyPreference("key", LegacyPreferenceValue.IntValue(4))),
                            ),
                            LegacySourcePreferences(
                                sourceKey = "source_11",
                                prefs = listOf(LegacyPreference("second", LegacyPreferenceValue.IntValue(5))),
                            ),
                        ),
                )
            val appStore = RecordingPreferenceStore()
            val report =
                withBackup(appStore, provider, dispatcher) { backup ->
                    backup.restoreOrThrow(
                        BackupFixtures.stream(payload),
                        flags = BackupConst.RESTORE_SOURCE_PREFS,
                    )
                }

            assertEquals(0, appStore.writeAllCalls)
            assertEquals(
                mapOf(
                    "key" to BackupPreferenceValue.IntValue(2),
                    "dup" to BackupPreferenceValue.BooleanValue(true),
                ),
                knownStore.values,
            )
            assertEquals(1, knownStore.writeAllCalls)
            assertEquals(2, report.restoredSourcePreferences)
            assertEquals(4, report.ignored.size)
            assertTrue(
                report.ignored.any {
                    it.reason == "duplicate preference key" && it.location == "source preferences source_11 dup"
                },
            )
            assertEquals(
                BackupIgnoredItem(
                    location = "source preferences source_11",
                    reason = "duplicate source preference key",
                ),
                report.ignored.single { it.reason == "duplicate source preference key" },
            )
            assertEquals(
                BackupIgnoredItem(
                    location = "source preferences source_99",
                    reason = "unknown source preference store",
                ),
                report.ignored.single { it.location == "source preferences source_99" },
            )
            assertEquals(
                BackupIgnoredItem(
                    location = "source preferences ../escape",
                    reason = "unknown source preference store",
                ),
                report.ignored.single { it.location == "source preferences ../escape" },
            )
            assertEquals(
                listOf("../escape"),
                provider.requested.filter { it == "../escape" },
            )
        }

    @Test
    fun `a runtime preference write failure rolls back earlier preferences and leaves the database unchanged`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val initialApp =
                mapOf(
                    "existing" to BackupPreferenceValue.StringValue("old"),
                    "untouched" to BackupPreferenceValue.IntValue(4),
                )
            val appStore = RecordingPreferenceStore(initialApp)
            val failingSourceStore =
                object : BackupPreferenceStore {
                    override fun getAll(): Map<String, BackupPreferenceValue> = emptyMap()

                    override fun removeAll(keys: Set<String>) = Unit

                    override fun writeAll(values: Map<String, BackupPreferenceValue>): Unit =
                        error("Preference write failed")
                }

            val provider = FakeSourcePreferenceProvider(mutableMapOf("source_1" to failingSourceStore))
            val payload =
                LegacyBackup(
                    entries = listOf(LegacyWork(source = 1, url = "/work", title = "Work", contentType = 0)),
                    preferences =
                        listOf(
                            LegacyPreference("existing", LegacyPreferenceValue.StringValue("new")),
                            LegacyPreference("added", LegacyPreferenceValue.IntValue(1)),
                        ),
                    sourcePreferences =
                        listOf(
                            LegacySourcePreferences(
                                sourceKey = "source_1",
                                prefs = listOf(LegacyPreference("key", LegacyPreferenceValue.IntValue(1))),
                            ),
                        ),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val backup =
                    LibraryBackup(
                        library = library,
                        ioDispatcher = dispatcher,
                        preferenceStore = appStore,
                        sourcePreferenceProvider = provider,
                    )
                val result =
                    backup.restoreWithReport(
                        BackupFixtures.stream(payload),
                        flags = BackupConst.RESTORE_APP_PREFS or BackupConst.RESTORE_SOURCE_PREFS,
                    )

                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull() is IllegalStateException)
                assertEquals(initialApp, appStore.getAll())
                assertTrue(library.fullSnapshot().works.isEmpty())
            }
        }

    @Test
    fun `a runtime preference store failure during write returns failure without throwing`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val failingStore =
                object : BackupPreferenceStore {
                    override fun getAll(): Map<String, BackupPreferenceValue> = error("Store read failed")

                    override fun removeAll(keys: Set<String>) = Unit

                    override fun writeAll(values: Map<String, BackupPreferenceValue>) = Unit
                }

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher, preferenceStore = failingStore)
                val result = backup.write(ByteArrayOutputStream(), flags = BackupConst.BACKUP_APP_PREFS)

                assertTrue(result.isFailure)
                assertTrue(result.exceptionOrNull() is IllegalStateException)
            }
        }

    private suspend fun <T> withBackup(
        appStore: BackupPreferenceStore,
        sourceProvider: BackupSourcePreferenceProvider?,
        dispatcher: CoroutineDispatcher,
        block: suspend (LibraryBackup) -> T,
    ): T =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val backup =
                LibraryBackup(
                    library = LibraryRepository(database, dispatcher),
                    ioDispatcher = dispatcher,
                    preferenceStore = appStore,
                    sourcePreferenceProvider = sourceProvider,
                )

            block(backup)
        }

    private suspend fun export(
        appStore: BackupPreferenceStore,
        provider: BackupSourcePreferenceProvider,
        dispatcher: CoroutineDispatcher,
        flags: Int,
    ): LegacyBackup {
        val output = ByteArrayOutputStream()

        withBackup(appStore, provider, dispatcher) { backup ->
            assertTrue(backup.write(output, flags = flags).isSuccess)
        }

        return decode(output.toByteArray())
    }

    private suspend fun LibraryBackup.restoreOrThrow(
        input: InputStream,
        flags: Int,
    ): BackupRestoreReport = restoreWithReport(input, flags).getOrThrow()

    private fun decode(bytes: ByteArray): LegacyBackup {
        val raw =
            GZIPInputStream(ByteArrayInputStream(bytes)).use { stream ->
                stream.readBytes()
            }

        return ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), raw)
    }

    private class RecordingPreferenceStore(
        initial: Map<String, BackupPreferenceValue> = emptyMap(),
    ) : BackupPreferenceStore {
        val values = LinkedHashMap(initial)
        val writeHistory = mutableListOf<Map<String, BackupPreferenceValue>>()
        var writeAllCalls: Int = 0
            private set

        override fun getAll(): Map<String, BackupPreferenceValue> = values.toMap()

        override fun removeAll(keys: Set<String>) {
            for (key in keys) {
                values.remove(key)
            }
        }

        override fun writeAll(values: Map<String, BackupPreferenceValue>) {
            writeAllCalls += 1
            writeHistory += values.toMap()
            this.values.putAll(values)
        }
    }

    private class FakeSourcePreferenceProvider(
        private val sourceStores: MutableMap<String, BackupPreferenceStore>,
    ) : BackupSourcePreferenceProvider {
        val requested = mutableListOf<String>()

        override fun stores(): Map<String, BackupPreferenceStore> = sourceStores.toMap()

        override fun store(sourceKey: String): BackupPreferenceStore? {
            requested += sourceKey

            return sourceStores[sourceKey]
        }
    }
}
