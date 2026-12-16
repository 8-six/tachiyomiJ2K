package eu.kanade.tachiyomi.data.backup

import android.content.Context
import android.content.SharedPreferences
import eu.kanade.tachiyomi.core.backup.BackupPreferenceValue
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AndroidBackupPreferenceStoreTest {
    private lateinit var context: Context
    private lateinit var preferences: SharedPreferences

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        preferences = context.getSharedPreferences("backup-preference-store-test", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
    }

    @Test
    fun `reads stored shared preferences as typed backup values`() {
        preferences
            .edit()
            .putBoolean("bool", true)
            .putInt("int", 4)
            .putLong("long", 9L)
            .putFloat("float", 1.5f)
            .putString("string", "text")
            .putStringSet("set", setOf("a", "b"))
            .commit()

        val store = AndroidBackupPreferenceStore(preferences)

        assertEquals(
            mapOf(
                "bool" to BackupPreferenceValue.BooleanValue(true),
                "int" to BackupPreferenceValue.IntValue(4),
                "long" to BackupPreferenceValue.LongValue(9L),
                "float" to BackupPreferenceValue.FloatValue(1.5f),
                "string" to BackupPreferenceValue.StringValue("text"),
                "set" to BackupPreferenceValue.StringSetValue(setOf("a", "b")),
            ),
            store.getAll(),
        )
    }

    @Test
    fun `writes a typed batch and skips unsupported values`() {
        val store = AndroidBackupPreferenceStore(AndroidPreferenceStore(preferences))

        store.writeAll(
            mapOf(
                "bool" to BackupPreferenceValue.BooleanValue(false),
                "int" to BackupPreferenceValue.IntValue(4),
                "long" to BackupPreferenceValue.LongValue(9L),
                "float" to BackupPreferenceValue.FloatValue(1.5f),
                "string" to BackupPreferenceValue.StringValue("text"),
                "set" to BackupPreferenceValue.StringSetValue(setOf("a", "b")),
                "unsupported" to BackupPreferenceValue.Unsupported,
            ),
        )

        assertFalse(preferences.getBoolean("bool", true))
        assertEquals(4, preferences.getInt("int", 0))
        assertEquals(9L, preferences.getLong("long", 0L))
        assertEquals(1.5f, preferences.getFloat("float", 0f))
        assertEquals("text", preferences.getString("string", null))
        assertEquals(setOf("a", "b"), preferences.getStringSet("set", emptySet()))
        assertFalse(preferences.contains("unsupported"))
        assertTrue(preferences.all["int"] is Int)
        assertNull(preferences.all["missing"])

        store.removeAll(setOf("int", "missing"))
        assertNull(preferences.all["int"])
        assertEquals("text", preferences.getString("string", null))

        preferences.edit().clear().commit()
        store.writeAll(mapOf("empty" to BackupPreferenceValue.Unsupported))
        store.removeAll(emptySet())
        assertTrue(preferences.all.isEmpty())
    }
}
