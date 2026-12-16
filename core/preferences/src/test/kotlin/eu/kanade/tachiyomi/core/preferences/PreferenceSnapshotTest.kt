package eu.kanade.tachiyomi.core.preferences

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PreferenceSnapshotTest {
    @Test
    fun `capture keeps every supported type and excludes private keys by default`() {
        val fake = FakeSharedPreferences()
        val store = AndroidPreferenceStore(fake)

        store.getBoolean("boolean", false).set(true)
        store.getInt("int", 0).set(7)
        store.getLong("long", 0L).set(9L)
        store.getFloat("float", 0f).set(1.5f)
        store.getString(key = "string", defaultValue = "").set("value")
        store.getStringSet("set", emptySet()).set(setOf("a", "b"))
        store.getString(key = Preference.privateKey("secret"), defaultValue = "").set("hidden")

        val snapshot = PreferenceSnapshot.capture(store)

        assertEquals(
            mapOf(
                "boolean" to PreferenceValue.BooleanValue(true),
                "int" to PreferenceValue.IntValue(7),
                "long" to PreferenceValue.LongValue(9L),
                "float" to PreferenceValue.FloatValue(1.5f),
                "string" to PreferenceValue.StringValue("value"),
                "set" to PreferenceValue.StringSetValue(setOf("a", "b")),
            ),
            snapshot.values,
        )
    }

    @Test
    fun `capture includes private keys when requested`() {
        val fake = FakeSharedPreferences()
        val store = AndroidPreferenceStore(fake)

        store.getString(key = Preference.privateKey("secret"), defaultValue = "").set("hidden")

        val snapshot = PreferenceSnapshot.capture(store, includePrivate = true)

        assertEquals(
            mapOf(Preference.privateKey("secret") to PreferenceValue.StringValue("hidden")),
            snapshot.values,
        )
    }

    @Test
    fun `restore applies valid entries in one write and reports type mismatches and private keys`() {
        val fake = FakeSharedPreferences()
        val store = AndroidPreferenceStore(fake)

        store.getInt("same", 0).set(1)
        store.getString(key = "mismatch", defaultValue = "").set("old")
        val snapshot =
            PreferenceSnapshot(
                mapOf(
                    "same" to PreferenceValue.IntValue(2),
                    "absent" to PreferenceValue.StringValue("new"),
                    "mismatch" to PreferenceValue.IntValue(3),
                    Preference.privateKey("secret") to PreferenceValue.StringValue("hidden"),
                ),
            )
        val before = fake.applyCount

        val report = snapshot.restoreTo(store, includePrivate = false)

        assertEquals(setOf("same", "absent"), report.restoredKeys)
        assertEquals(2, report.ignored.size)
        assertEquals(
            PreferenceRestoreReport.IgnoredPreference(
                key = "mismatch",
                value = PreferenceValue.IntValue(3),
                reason = PreferenceRestoreReport.Reason.TYPE_MISMATCH,
            ),
            report.ignored.first { it.key == "mismatch" },
        )
        assertEquals(
            PreferenceRestoreReport.IgnoredPreference(
                key = Preference.privateKey("secret"),
                value = PreferenceValue.StringValue("hidden"),
                reason = PreferenceRestoreReport.Reason.PRIVATE_KEY,
            ),
            report.ignored.first { it.key == Preference.privateKey("secret") },
        )
        assertEquals(before + 1, fake.applyCount)
        assertEquals(2, store.getInt("same", 0).get())
        assertEquals("new", store.getString(key = "absent", defaultValue = "").get())
        assertEquals("old", store.getString(key = "mismatch", defaultValue = "").get())
        assertFalse(store.getAll().containsKey(Preference.privateKey("secret")))
    }

    @Test
    fun `restore writes private keys when requested`() {
        val store = AndroidPreferenceStore(FakeSharedPreferences())
        val snapshot =
            PreferenceSnapshot(
                mapOf(
                    Preference.privateKey("secret") to PreferenceValue.StringValue("hidden"),
                ),
            )

        val report = snapshot.restoreTo(store, includePrivate = true)

        assertEquals(setOf(Preference.privateKey("secret")), report.restoredKeys)
        assertTrue(report.ignored.isEmpty())
        assertEquals("hidden", store.getString(key = Preference.privateKey("secret"), defaultValue = "").get())
    }

    @Test
    fun `restore rejects every mismatched type and leaves the store untouched`() {
        val fake = FakeSharedPreferences()
        val store = AndroidPreferenceStore(fake)

        store.getBoolean("boolean", false).set(true)
        store.getInt("int", 0).set(1)
        store.getLong("long", 0L).set(2L)
        store.getFloat("float", 0f).set(3f)
        store.getString(key = "string", defaultValue = "").set("old")
        store.getStringSet("set", emptySet()).set(setOf("old"))
        val before = fake.getAll()
        val beforeApplyCount = fake.applyCount

        val snapshot =
            PreferenceSnapshot(
                mapOf(
                    "boolean" to PreferenceValue.StringValue("wrong"),
                    "int" to PreferenceValue.BooleanValue(true),
                    "long" to PreferenceValue.IntValue(1),
                    "float" to PreferenceValue.LongValue(2L),
                    "string" to PreferenceValue.StringSetValue(setOf("wrong")),
                    "set" to PreferenceValue.FloatValue(4f),
                ),
            )

        val report = snapshot.restoreTo(store)

        assertTrue(report.restoredKeys.isEmpty())
        assertEquals(6, report.ignored.size)
        assertTrue(report.ignored.all { it.reason == PreferenceRestoreReport.Reason.TYPE_MISMATCH })
        assertEquals(before, fake.getAll())
        assertEquals(beforeApplyCount, fake.applyCount)
    }

    @Test
    fun `single preference write uses one apply and leaves other keys untouched`() {
        val fake = FakeSharedPreferences()
        val store = AndroidPreferenceStore(fake)

        store.getInt("other", 0).set(1)
        val before = fake.applyCount

        store.getInt("counter", 0).set(3)

        assertEquals(before + 1, fake.applyCount)
        assertEquals(3, store.getInt("counter", 0).get())
        assertEquals(1, store.getInt("other", 0).get())
    }

    @Test
    fun `restore round-trips all supported types between stores`() {
        val source = AndroidPreferenceStore(FakeSharedPreferences())

        source.getBoolean("boolean", false).set(true)
        source.getInt("int", 0).set(4)
        source.getLong("long", 0L).set(5L)
        source.getFloat("float", 0f).set(2.5f)
        source.getString(key = "string", defaultValue = "").set("text")
        source.getStringSet("set", emptySet()).set(setOf("x", "y"))
        val snapshot = PreferenceSnapshot.capture(source)
        val target = AndroidPreferenceStore(FakeSharedPreferences())

        val report = snapshot.restoreTo(target)

        assertEquals(snapshot.values.keys, report.restoredKeys)
        assertTrue(report.ignored.isEmpty())
        assertEquals(snapshot, PreferenceSnapshot.capture(target))
    }

    @Test
    fun `values reject unsupported raw types`() {
        assertNull(PreferenceValue.from(Unit))
        assertNull(PreferenceValue.from(setOf(1)))
        assertEquals(PreferenceValue.StringSetValue(setOf("one")), PreferenceValue.from(setOf("one")))
    }
}
