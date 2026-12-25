@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass", "LongMethod") // Wire format matrices share serializers and field parsers.
class BackupFormatTest {
    @Test
    fun `BackupConst matches the J2K flag values`() {
        assertEquals(0x1, BackupConst.BACKUP_CATEGORY)
        assertEquals(0x1, BackupConst.BACKUP_CATEGORY_MASK)
        assertEquals(0x2, BackupConst.BACKUP_CHAPTER)
        assertEquals(0x2, BackupConst.BACKUP_CHAPTER_MASK)
        assertEquals(0x4, BackupConst.BACKUP_HISTORY)
        assertEquals(0x4, BackupConst.BACKUP_HISTORY_MASK)
        assertEquals(0x8, BackupConst.BACKUP_TRACK)
        assertEquals(0x8, BackupConst.BACKUP_TRACK_MASK)
        assertEquals(0x10, BackupConst.BACKUP_APP_PREFS)
        assertEquals(0x10, BackupConst.BACKUP_APP_PREFS_MASK)
        assertEquals(0x20, BackupConst.BACKUP_SOURCE_PREFS)
        assertEquals(0x20, BackupConst.BACKUP_SOURCE_PREFS_MASK)
        assertEquals(0x40, BackupConst.BACKUP_CUSTOM_INFO)
        assertEquals(0x40, BackupConst.BACKUP_CUSTOM_INFO_MASK)
        assertEquals(0x80, BackupConst.BACKUP_READ_MANGA)
        assertEquals(0x80, BackupConst.BACKUP_READ_MANGA_MASK)
        assertEquals(0x100, BackupConst.BACKUP_EXTENSION_REPOS)
        assertEquals(0x100, BackupConst.BACKUP_EXTENSION_REPOS_MASK)
        assertEquals(0x200, BackupConst.BACKUP_PRIVATE_PREFS)
        assertEquals(0x200, BackupConst.BACKUP_PRIVATE_PREFS_MASK)
        assertEquals(0x17F, BackupConst.BACKUP_ALL)
        assertEquals(0x1, BackupConst.RESTORE_LIBRARY)
        assertEquals(0x1, BackupConst.RESTORE_LIBRARY_MASK)
        assertEquals(0x2, BackupConst.RESTORE_CATEGORY)
        assertEquals(0x2, BackupConst.RESTORE_CATEGORY_MASK)
        assertEquals(0x4, BackupConst.RESTORE_APP_PREFS)
        assertEquals(0x4, BackupConst.RESTORE_APP_PREFS_MASK)
        assertEquals(0x8, BackupConst.RESTORE_EXTENSION_REPOS)
        assertEquals(0x8, BackupConst.RESTORE_EXTENSION_REPOS_MASK)
        assertEquals(0x10, BackupConst.RESTORE_SOURCE_PREFS)
        assertEquals(0x10, BackupConst.RESTORE_SOURCE_PREFS_MASK)
        assertEquals(0x1F, BackupConst.RESTORE_ALL)
        assertEquals(
            setOf("extension_repos", "extension_repo_metadata"),
            BackupConst.EXTENSION_REPO_PREFERENCE_KEYS,
        )
        assertEquals("__PRIVATE_", BackupConst.PRIVATE_PREFERENCE_PREFIX)
    }

    @Test
    fun `backup filename and regex match the J2K format`() {
        val previousZone = TimeZone.getDefault()
        val previousLocale = Locale.getDefault()

        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            Locale.setDefault(Locale.US)
            val date = Date(1_797_421_234_000L)
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(date)
            val name = Backup.getBackupFilename(applicationId = "eu.kanade.tachiyomi.debug", date = date)

            assertEquals("eu.kanade.tachiyomi.debug_$stamp.${Backup.FORMAT}", name)
            assertTrue(Backup.filenameRegex.matches(name))
            assertTrue(Backup.filenameRegex.matches("eu.kanade.tachiyomi_$stamp.tachibk"))
            assertTrue(Backup.filenameRegex.matches("eu.kanade.tachiyomi.nightly_$stamp.proto.gz"))
            assertTrue(Backup.filenameRegex.matches("tachiyomi_$stamp.tachibk"))
            assertTrue(Backup.filenameRegex.matches("_$stamp.tachibk"))
            assertFalse(Backup.filenameRegex.matches("com.example.reader_$stamp.tachibk"))
            assertFalse(Backup.filenameRegex.matches("eu.kanade.tachiyomi_$stamp.zip"))
            assertFalse(Backup.filenameRegex.matches("eu.kanade.tachiyomi_$stamp.tachibk.bak"))
            assertFalse(Backup.filenameRegex.matches("prefix_eu.kanade.tachiyomi_$stamp.tachibk"))
        } finally {
            TimeZone.setDefault(previousZone)
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun `schema and debug info expose format version flags report and schema`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val schema = Backup.schema

            assertTrue(schema.isNotBlank())
            assertTrue(schema.contains("LegacyBackup"))
            assertTrue(schema.contains("customCover"))

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val backup = LibraryBackup(LibraryRepository(TachiDatabase(driver), dispatcher), dispatcher)
                val initial = backup.debugInfo()

                assertEquals(Backup.FORMAT, initial.format)
                assertEquals(Backup.VERSION, initial.version)
                assertEquals(BackupConst.BACKUP_ALL, initial.backupFlags)
                assertEquals(BackupConst.RESTORE_ALL, initial.restoreFlags)
                assertNull(initial.lastRestoreReport)
                assertNull(initial.report)
                assertEquals(schema, initial.schema)

                val output = ByteArrayOutputStream()

                assertTrue(backup.write(output, flags = BackupConst.BACKUP_CHAPTER).isSuccess)
                assertEquals(BackupConst.BACKUP_CHAPTER, backup.debugInfo().backupFlags)

                val restored =
                    backup.restoreWithReport(
                        BackupFixtures.sampleStream(),
                        flags = BackupConst.RESTORE_CATEGORY,
                    )
                val report = restored.getOrThrow()
                val debug = backup.debugInfo()

                assertEquals(BackupConst.BACKUP_CHAPTER, debug.backupFlags)
                assertEquals(BackupConst.RESTORE_CATEGORY, debug.restoreFlags)
                assertEquals(report, debug.lastRestoreReport)
                assertEquals(report, debug.report)
                assertNotNull(debug.lastRestoreReport)
            }
        }

    @Test
    fun `every J2K wire field number and the three Tachi fields are encoded`() {
        val backup =
            LegacyBackup(
                entries = listOf(fullWork()),
                categories = listOf(fullCategory()),
                brokenSources = listOf(LegacyBrokenSource(name = "Broken", sourceId = 78)),
                sources = listOf(LegacySource(name = "Source", sourceId = 77)),
                preferences = listOf(LegacyPreference(key = "key", value = LegacyPreferenceValue.IntValue(9))),
                sourcePreferences =
                    listOf(
                        LegacySourcePreferences(
                            sourceKey = "source_77",
                            prefs =
                                listOf(
                                    LegacyPreference(key = "src", value = LegacyPreferenceValue.StringValue("v")),
                                ),
                        ),
                    ),
            )

        val top = fields(encode(backup))

        assertTrue(top.has(1, WireType.LENGTH))
        assertTrue(top.has(2, WireType.LENGTH))
        assertTrue(top.has(100, WireType.LENGTH))
        assertTrue(top.has(101, WireType.LENGTH))
        assertTrue(top.has(104, WireType.LENGTH))
        assertTrue(top.has(105, WireType.LENGTH))

        val brokenSource = fields(top.bytes(100))

        assertEquals(setOf(1, 2), brokenSource.map.keys)
        assertEquals("Broken", brokenSource.string(1))
        assertEquals(78L, brokenSource.varint(2))
        val source = fields(top.bytes(101))

        assertTrue(source.has(1, WireType.LENGTH))
        assertTrue(source.has(2, WireType.VARINT))
        assertEquals("Source", source.string(1))
        assertEquals(77L, source.varint(2))

        val work = fields(top.bytes(1))
        val workFields =
            setOf(
                1,
                2,
                3,
                4,
                5,
                6,
                7,
                8,
                9,
                13,
                14,
                16,
                17,
                18,
                100,
                101,
                102,
                103,
                104,
                105,
                108,
                112,
                602,
                800,
                801,
                802,
                804,
                805,
                810,
                811,
                812,
                813,
                900,
                901,
                902,
                1000,
                1001,
            )

        assertEquals(workFields, work.map.keys)

        val chapter = fields(work.bytes(16))

        assertEquals(
            setOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 13, 800, 801, 802),
            chapter.map.keys,
        )
        val brokenHistory = fields(work.bytes(102))

        assertEquals(setOf(1, 2, 3), brokenHistory.map.keys)
        assertEquals("/work/broken", brokenHistory.string(1))
        assertEquals(5L, brokenHistory.varint(2))
        assertEquals(6L, brokenHistory.varint(3))
        val history = fields(work.bytes(104))

        assertEquals(setOf(1, 2, 3), history.map.keys)
        val tracking = fields(work.bytes(18))

        assertEquals(setOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 100), tracking.map.keys)
        val highlight = fields(work.bytes(902))

        assertEquals(setOf(1, 2, 3, 4, 5, 6, 7), highlight.map.keys)
        val member = fields(work.bytes(810))

        assertEquals(setOf(1, 2, 3, 4, 5, 6, 7), member.map.keys)
        assertEquals(listOf<Byte>(9, 8, 7), work.bytes(1000).toList())
        assertEquals(1L, work.varint(1001))

        val category = fields(top.bytes(2))

        assertEquals(
            setOf(1, 2, 3, 100, 800, 803, 804, 805, 806, 807, 808),
            category.map.keys,
        )

        val preference = fields(top.bytes(104))

        assertEquals(setOf(1, 2), preference.map.keys)
        assertEquals("key", preference.string(1))
        val preferenceValue = fields(preference.bytes(2))

        assertEquals("eu.kanade.tachiyomi.data.backup.models.IntPreferenceValue", preferenceValue.string(1))
        val sourcePreferences = fields(top.bytes(105))

        assertEquals(setOf(1, 2), sourcePreferences.map.keys)
        assertEquals("source_77", sourcePreferences.string(1))
        val sourcePreference = fields(sourcePreferences.bytes(2))

        assertEquals(setOf(1, 2), sourcePreference.map.keys)
    }

    @Test
    fun `preference values use the J2K sealed wrapper type name and nested value field`() {
        val values =
            listOf(
                LegacyPreferenceValue.BooleanValue(true) to "BooleanPreferenceValue",
                LegacyPreferenceValue.IntValue(7) to "IntPreferenceValue",
                LegacyPreferenceValue.LongValue(9L) to "LongPreferenceValue",
                LegacyPreferenceValue.FloatValue(1.5f) to "FloatPreferenceValue",
                LegacyPreferenceValue.StringValue("text") to "StringPreferenceValue",
                LegacyPreferenceValue.StringSetValue(listOf("a", "b")) to "StringSetPreferenceValue",
            )

        for ((value, simpleName) in values) {
            val backup =
                LegacyBackup(
                    preferences = listOf(LegacyPreference(key = "key", value = value)),
                )
            val top = fields(encode(backup))
            val preference = fields(top.bytes(104))
            val wrapper = fields(preference.bytes(2))

            assertEquals(
                "eu.kanade.tachiyomi.data.backup.models.$simpleName",
                wrapper.string(1),
            )

            val payload = fields(wrapper.bytes(2))

            assertTrue(
                payload.has(1, WireType.VARINT) || payload.has(1, WireType.LENGTH) || payload.has(1, WireType.FIXED32),
            )
        }

        val backup =
            LegacyBackup(
                preferences =
                    values.mapIndexed { index, (value, _) ->
                        LegacyPreference(key = "key$index", value = value)
                    },
            )
        val decoded = ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), encode(backup))

        assertEquals(values.map { it.first }, decoded.preferences.map { it.value })
    }

    @Test
    fun `model round trip keeps every field including broken sources and histories`() {
        val backup =
            LegacyBackup(
                entries = listOf(fullWork()),
                categories = listOf(fullCategory()),
                brokenSources = listOf(LegacyBrokenSource(name = "Broken source", sourceId = 78)),
                sources = listOf(LegacySource(name = "Source", sourceId = 77)),
                preferences = listOf(LegacyPreference(key = "key", value = LegacyPreferenceValue.StringValue("v"))),
                sourcePreferences =
                    listOf(
                        LegacySourcePreferences(
                            sourceKey = "source_77",
                            prefs = listOf(LegacyPreference(key = "src", value = LegacyPreferenceValue.LongValue(5))),
                        ),
                    ),
            )

        val raw = encode(backup)
        val decoded = ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), raw)
        val decodedWork = decoded.entries.single()

        assertEquals("Source", decoded.sources.single().name)
        assertEquals(
            LegacyBrokenSource(name = "Broken source", sourceId = 78),
            decoded.brokenSources.single(),
        )
        assertEquals(
            LegacyBrokenHistory(url = "/work/broken", lastRead = 5, readDuration = 6),
            decodedWork.brokenHistory.single(),
        )
        assertTrue(decodedWork.customCover!!.contentEquals(byteArrayOf(9, 8, 7)))
        assertTrue(decodedWork.customGenresOverridden == true)
        assertEquals(7, decodedWork.chapters.single().bookmarkColor)
        assertEquals("member title", decodedWork.mergedMembers.single().title)
        assertEquals("highlight text", decodedWork.highlights.single().text)
    }

    @Test
    fun `raw legacy broken fields decode and restore with skipped items reported`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val raw = rawLegacyBackupWithBrokenFields()
            val decoded =
                ProtoBuf.decodeFromByteArray(
                    LegacyBackup.serializer(),
                    LegacyBrokenFieldRemapper.remap(raw),
                )

            assertEquals(
                LegacyBrokenSource(name = "Broken source", sourceId = 77),
                decoded.brokenSources.single(),
            )
            assertEquals(
                listOf(
                    LegacyBrokenHistory(url = "/broken/ch1", lastRead = 123, readDuration = 45),
                    LegacyBrokenHistory(url = "", lastRead = 9, readDuration = 0),
                ),
                decoded.entries.single().brokenHistory,
            )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)
                val report = backup.restoreWithReport(ByteArrayInputStream(raw)).getOrThrow()
                val restored = library.fullSnapshot().works.single()
                val history = restored.history.single()

                assertEquals(1, report.restoredWorks)
                assertEquals(1, report.restoredHistoryEntries)
                assertEquals(WorkKey(50L, "/broken"), restored.work.key)
                assertEquals("Broken work", restored.work.title)
                assertEquals("/broken/ch1", history.chapterPath)
                assertEquals(123L, history.lastRead)
                assertEquals(45L, history.readDuration)
                assertTrue(report.ignored.any { issue -> issue.reason == "empty history url" })
            }
        }

    @Test
    fun `raw J2K preference messages decode through the sealed wrapper`() {
        val floatBits = 1.5f.toRawBits()
        val floatBytes =
            byteArrayOf(
                floatBits.and(0xFF).toByte(),
                floatBits.ushr(8).and(0xFF).toByte(),
                floatBits.ushr(16).and(0xFF).toByte(),
                floatBits.ushr(24).and(0xFF).toByte(),
            )
        val raw =
            listOf(
                rawPreference("boolean", rawValue("BooleanPreferenceValue", rawVarintField(1, 1))),
                rawPreference("int", rawValue("IntPreferenceValue", rawVarintField(1, 7))),
                rawPreference("long", rawValue("LongPreferenceValue", rawVarintField(1, 9))),
                rawPreference("float", rawValue("FloatPreferenceValue", rawFixed32Field(1, floatBytes))),
                rawPreference("string", rawValue("StringPreferenceValue", rawStringField(1, "text"))),
                rawPreference(
                    "set",
                    rawValue(
                        "StringSetPreferenceValue",
                        rawStringField(1, "a") + rawStringField(1, "b"),
                    ),
                ),
            ).fold(ByteArray(0)) { total, preference -> total + rawBytesField(104, preference) }

        val decoded = ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), raw)

        assertEquals(
            listOf(
                LegacyPreference("boolean", LegacyPreferenceValue.BooleanValue(true)),
                LegacyPreference("int", LegacyPreferenceValue.IntValue(7)),
                LegacyPreference("long", LegacyPreferenceValue.LongValue(9)),
                LegacyPreference("float", LegacyPreferenceValue.FloatValue(1.5f)),
                LegacyPreference("string", LegacyPreferenceValue.StringValue("text")),
                LegacyPreference("set", LegacyPreferenceValue.StringSetValue(listOf("a", "b"))),
            ),
            decoded.preferences,
        )
    }

    @Test
    fun `every model carries positive ProtoNumber annotations`() {
        assertEquals(
            mapOf(
                "entries" to 1,
                "categories" to 2,
                "brokenSources" to 100,
                "sources" to 101,
                "preferences" to 104,
                "sourcePreferences" to 105,
            ),
            fieldNumbers(LegacyBackup.serializer()),
        )
        assertEquals(
            mapOf(
                "source" to 1,
                "url" to 2,
                "title" to 3,
                "artist" to 4,
                "author" to 5,
                "description" to 6,
                "genre" to 7,
                "status" to 8,
                "thumbnailUrl" to 9,
                "dateAdded" to 13,
                "viewer" to 14,
                "chapters" to 16,
                "categories" to 17,
                "tracking" to 18,
                "favorite" to 100,
                "chapterFlags" to 101,
                "brokenHistory" to 102,
                "viewerFlags" to 103,
                "history" to 104,
                "updateStrategy" to 105,
                "excludedScanlators" to 108,
                "memo" to 112,
                "customStatus" to 602,
                "customTitle" to 800,
                "customArtist" to 801,
                "customAuthor" to 802,
                "customDescription" to 804,
                "customGenre" to 805,
                "mergedMembers" to 810,
                "scanlatorPriority" to 811,
                "smartMergeMode" to 812,
                "preferredTracker" to 813,
                "contentType" to 900,
                "contentTypeLocked" to 901,
                "highlights" to 902,
                "customCover" to 1000,
                "customGenresOverridden" to 1001,
            ),
            fieldNumbers(LegacyWork.serializer()),
        )
        assertEquals(
            mapOf(
                "url" to 1,
                "name" to 2,
                "scanlator" to 3,
                "read" to 4,
                "bookmarked" to 5,
                "position" to 6,
                "dateFetch" to 7,
                "dateUpload" to 8,
                "chapterNumber" to 9,
                "sourceOrder" to 10,
                "memo" to 13,
                "pagesLeft" to 800,
                "bookmarkColor" to 801,
                "blacklisted" to 802,
            ),
            fieldNumbers(LegacyChapter.serializer()),
        )
        assertEquals(
            mapOf(
                "name" to 1,
                "order" to 2,
                "id" to 3,
                "flags" to 100,
                "mangaSort" to 800,
                "parentName" to 803,
                "trackerStatus" to 804,
                "updateInterval" to 805,
                "dateAdded" to 806,
                "dateModified" to 807,
                "contentType" to 808,
            ),
            fieldNumbers(LegacyCategory.serializer()),
        )
        assertEquals(
            mapOf(
                "syncId" to 1,
                "libraryId" to 2,
                "mediaIdInt" to 3,
                "trackingUrl" to 4,
                "title" to 5,
                "lastChapterRead" to 6,
                "totalChapters" to 7,
                "score" to 8,
                "status" to 9,
                "startedReadingDate" to 10,
                "finishedReadingDate" to 11,
                "isPrivate" to 12,
                "mediaId" to 100,
            ),
            fieldNumbers(LegacyTracking.serializer()),
        )
        assertEquals(
            mapOf("url" to 1, "lastRead" to 2, "readDuration" to 3),
            fieldNumbers(LegacyHistory.serializer()),
        )
        // LegacyBrokenFieldRemapper shifts the J2K field 0 wire tags to these positive model fields.
        assertEquals(
            mapOf("url" to 1, "lastRead" to 2, "readDuration" to 3),
            fieldNumbers(LegacyBrokenHistory.serializer()),
        )
        assertEquals(
            mapOf("name" to 1, "sourceId" to 2),
            fieldNumbers(LegacySource.serializer()),
        )
        assertEquals(
            mapOf("name" to 1, "sourceId" to 2),
            fieldNumbers(LegacyBrokenSource.serializer()),
        )
        assertEquals(
            mapOf(
                "chapterUrl" to 1,
                "start" to 2,
                "end" to 3,
                "text" to 4,
                "color" to 5,
                "note" to 6,
                "dateCreated" to 7,
            ),
            fieldNumbers(LegacyHighlight.serializer()),
        )
        assertEquals(
            mapOf(
                "source" to 1,
                "url" to 2,
                "title" to 3,
                "thumbnailUrl" to 4,
                "priority" to 5,
                "isInfoManga" to 6,
                "getChapterUpdates" to 7,
            ),
            fieldNumbers(LegacyMergedMember.serializer()),
        )
        assertEquals(
            mapOf("key" to 1, "value" to 2),
            fieldNumbers(LegacyPreference.serializer()),
        )
        assertEquals(
            mapOf("sourceKey" to 1, "prefs" to 2),
            fieldNumbers(LegacySourcePreferences.serializer()),
        )
        assertEquals(
            mapOf("value" to 1),
            fieldNumbers(LegacyPreferenceValue.BooleanValue.serializer()),
        )
        assertEquals(
            mapOf("value" to 1),
            fieldNumbers(LegacyPreferenceValue.IntValue.serializer()),
        )
        assertEquals(
            mapOf("value" to 1),
            fieldNumbers(LegacyPreferenceValue.LongValue.serializer()),
        )
        assertEquals(
            mapOf("value" to 1),
            fieldNumbers(LegacyPreferenceValue.FloatValue.serializer()),
        )
        assertEquals(
            mapOf("value" to 1),
            fieldNumbers(LegacyPreferenceValue.StringValue.serializer()),
        )
        assertEquals(
            mapOf("value" to 1),
            fieldNumbers(LegacyPreferenceValue.StringSetValue.serializer()),
        )
    }

    private fun fieldNumbers(serializer: KSerializer<*>): Map<String, Int> {
        val descriptor = serializer.descriptor

        return (0 until descriptor.elementsCount).associate { index ->
            descriptor.getElementName(index) to
                descriptor
                    .getElementAnnotations(index)
                    .filterIsInstance<ProtoNumber>()
                    .single()
                    .number
        }
    }

    private fun rawLegacyBackupWithBrokenFields(): ByteArray {
        val brokenSource = rawStringField(0, "Broken source") + rawVarintField(1, 77)
        val validHistory =
            rawStringField(0, "/broken/ch1") +
                rawVarintField(1, 123) +
                rawVarintField(2, 45)
        val invalidHistory = rawStringField(0, "") + rawVarintField(1, 9)
        val work =
            rawVarintField(1, 50) +
                rawStringField(2, "/broken") +
                rawStringField(3, "Broken work") +
                rawBytesField(102, validHistory) +
                rawBytesField(102, invalidHistory)

        return rawBytesField(100, brokenSource) + rawBytesField(1, work)
    }

    private fun rawPreference(
        key: String,
        value: ByteArray,
    ): ByteArray = rawStringField(1, key) + rawBytesField(2, value)

    private fun rawValue(
        simpleName: String,
        payload: ByteArray,
    ): ByteArray =
        rawStringField(1, "eu.kanade.tachiyomi.data.backup.models.$simpleName") +
            rawBytesField(2, payload)

    private fun rawStringField(
        field: Int,
        value: String,
    ): ByteArray = rawBytesField(field, value.encodeToByteArray())

    private fun rawBytesField(
        field: Int,
        value: ByteArray,
    ): ByteArray = rawTag(field, 2) + rawVarint(value.size.toLong()) + value

    private fun rawVarintField(
        field: Int,
        value: Long,
    ): ByteArray = rawTag(field, 0) + rawVarint(value)

    private fun rawFixed32Field(
        field: Int,
        value: ByteArray,
    ): ByteArray = rawTag(field, 5) + value

    private fun rawTag(
        field: Int,
        wireType: Int,
    ): ByteArray = rawVarint(field.shl(3).or(wireType).toLong())

    private fun rawVarint(value: Long): ByteArray {
        var remaining = value
        val output = ByteArrayOutputStream()

        while (true) {
            if (remaining and 0x7FL.inv() == 0L) {
                output.write(remaining.toInt())

                return output.toByteArray()
            }

            output.write(remaining.and(0x7F).or(0x80).toInt())
            remaining = remaining ushr 7
        }
    }

    private fun encode(backup: LegacyBackup): ByteArray = ProtoBuf.encodeToByteArray(LegacyBackup.serializer(), backup)

    private fun fullWork(): LegacyWork =
        LegacyWork(
            source = 77,
            url = "/work",
            title = "Work",
            artist = "Artist",
            author = "Author",
            description = "Description",
            genre = listOf("Action"),
            status = 2,
            thumbnailUrl = "https://example.test/cover",
            dateAdded = 123,
            viewer = 3,
            chapters =
                listOf(
                    LegacyChapter(
                        url = "/work/ch1",
                        name = "Chapter",
                        scanlator = "Group",
                        read = true,
                        bookmarked = true,
                        position = 5,
                        sourceOrder = 2,
                        dateFetch = 10,
                        dateUpload = 20,
                        chapterNumber = 1.5f,
                        memo = """{"m":"c"}""",
                        pagesLeft = 3,
                        bookmarkColor = 7,
                        blacklisted = true,
                    ),
                ),
            categories = listOf(4),
            tracking =
                listOf(
                    LegacyTracking(
                        syncId = 1,
                        libraryId = 2,
                        mediaIdInt = 3,
                        trackingUrl = "https://track.example.test",
                        title = "Track",
                        lastChapterRead = 2.5f,
                        totalChapters = 10,
                        score = 8.5f,
                        status = 1,
                        startedReadingDate = 30,
                        finishedReadingDate = 40,
                        isPrivate = true,
                        mediaId = 99,
                    ),
                ),
            favorite = false,
            chapterFlags = 1,
            brokenHistory =
                listOf(
                    LegacyBrokenHistory(
                        url = "/work/broken",
                        lastRead = 5,
                        readDuration = 6,
                    ),
                ),
            viewerFlags = 4,
            history = listOf(LegacyHistory(url = "/work/ch1", lastRead = 11, readDuration = 12)),
            updateStrategy = 3,
            excludedScanlators = listOf("Group"),
            memo = """{"m":"w"}""",
            customStatus = 2,
            customTitle = "Custom title",
            customArtist = "Custom artist",
            customAuthor = "Custom author",
            customDescription = "Custom description",
            customGenre = listOf("Custom genre"),
            mergedMembers =
                listOf(
                    LegacyMergedMember(
                        source = 78,
                        url = "/member",
                        title = "member title",
                        thumbnailUrl = "https://example.test/member",
                        priority = 5,
                        isInfoManga = true,
                        getChapterUpdates = false,
                    ),
                ),
            scanlatorPriority = listOf("Group"),
            smartMergeMode = 2,
            preferredTracker = 1,
            contentType = 1,
            contentTypeLocked = true,
            highlights =
                listOf(
                    LegacyHighlight(
                        chapterUrl = "/work/ch1",
                        start = 1,
                        end = 3,
                        text = "highlight text",
                        color = 2,
                        note = "note",
                        dateCreated = 50,
                    ),
                ),
            customCover = byteArrayOf(9, 8, 7),
            customGenresOverridden = true,
        )

    private fun fullCategory(): LegacyCategory =
        LegacyCategory(
            name = "Category",
            order = 4,
            id = 6,
            flags = 1,
            mangaSort = 'a',
            parentName = "Parent",
            trackerStatus = 2,
            updateInterval = 3,
            dateAdded = 100,
            dateModified = 200,
            contentType = 1,
        )

    private enum class WireType(
        val value: Int,
    ) {
        VARINT(0),
        FIXED64(1),
        LENGTH(2),
        FIXED32(5),
    }

    private data class WireField(
        val number: Int,
        val type: WireType,
        val raw: ByteArray? = null,
        val value: Long? = null,
    )

    private class ParsedFields(
        val map: Map<Int, List<WireField>>,
    ) {
        fun has(
            number: Int,
            type: WireType,
        ): Boolean = map[number]?.any { it.type == type } == true

        fun bytes(number: Int): ByteArray =
            map.getValue(number).first { it.type == WireType.LENGTH }.raw ?: ByteArray(0)

        fun string(number: Int): String = bytes(number).decodeToString()

        fun varint(number: Int): Long = map.getValue(number).first { it.type == WireType.VARINT }.value ?: 0L
    }

    private fun fields(bytes: ByteArray): ParsedFields {
        val result = linkedMapOf<Int, MutableList<WireField>>()
        var index = 0

        while (index < bytes.size) {
            val tag = readVarint(bytes, index)

            index = tag.second
            val number = (tag.first ushr 3).toInt()
            val type = WireType.entries.single { it.value == tag.first.toInt().and(7) }
            val field =
                when (type) {
                    WireType.VARINT -> {
                        val value = readVarint(bytes, index)

                        index = value.second
                        WireField(number = number, type = type, value = value.first)
                    }

                    WireType.FIXED64 -> {
                        val raw = bytes.copyOfRange(fromIndex = index, toIndex = index + 8)

                        index += 8
                        WireField(number = number, type = type, raw = raw)
                    }

                    WireType.LENGTH -> {
                        val length = readVarint(bytes, index)

                        index = length.second
                        val end = index + length.first.toInt()
                        val raw = bytes.copyOfRange(fromIndex = index, toIndex = end)

                        index = end
                        WireField(number = number, type = type, raw = raw)
                    }

                    WireType.FIXED32 -> {
                        val raw = bytes.copyOfRange(fromIndex = index, toIndex = index + 4)

                        index += 4
                        WireField(number = number, type = type, raw = raw)
                    }
                }

            result.getOrPut(number, ::mutableListOf) += field
        }

        return ParsedFields(result)
    }

    private fun readVarint(
        bytes: ByteArray,
        start: Int,
    ): Pair<Long, Int> {
        var result = 0L
        var shift = 0
        var index = start

        while (true) {
            val byte = bytes[index].toInt() and 0xFF

            index += 1
            result = result or ((byte and 0x7F).toLong() shl shift)

            if (byte and 0x80 == 0) return result to index

            shift += 7
        }
    }
}
