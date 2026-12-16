package eu.kanade.tachiyomi.core.preferences

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AndroidPreferenceStoreTest {
    private lateinit var context: Context
    private lateinit var store: AndroidPreferenceStore

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        store = AndroidPreferenceStore(context.getSharedPreferences("preference_store_test", Context.MODE_PRIVATE))
        store.clear()
    }

    @Test
    fun `typed preferences read defaults write values and report presence`() {
        val stringPreference = store.getString(key = "string", defaultValue = "default")
        val longPreference = store.getLong("long", 1L)
        val intPreference = store.getInt("int", 2)
        val floatPreference = store.getFloat("float", 3.5f)
        val booleanPreference = store.getBoolean("boolean", false)
        val setPreference = store.getStringSet("set", setOf("default"))

        assertEquals("default", stringPreference.get())
        assertEquals(1L, longPreference.get())
        assertEquals(2, intPreference.get())
        assertEquals(3.5f, floatPreference.get())
        assertFalse(booleanPreference.get())
        assertEquals(setOf("default"), setPreference.get())
        assertFalse(stringPreference.isSet())

        stringPreference.set("value")
        longPreference.set(4L)
        intPreference.set(5)
        floatPreference.set(6.5f)
        booleanPreference.set(true)
        setPreference.set(setOf("a", "b"))

        assertEquals("value", stringPreference.get())
        assertEquals(4L, longPreference.get())
        assertEquals(5, intPreference.get())
        assertEquals(6.5f, floatPreference.get())
        assertTrue(booleanPreference.get())
        assertEquals(setOf("a", "b"), setPreference.get())
        assertTrue(stringPreference.isSet())

        stringPreference.delete()

        assertEquals("default", stringPreference.get())
        assertFalse(stringPreference.isSet())
    }

    @Test
    fun `string set preferences return defensive copies`() {
        val preference = store.getStringSet("set", emptySet())
        val input = mutableSetOf("a")

        preference.set(input)
        input += "b"

        assertEquals(setOf("a"), preference.get())

        val firstRead = preference.get()
        val secondRead = preference.get()

        assertNotSame(firstRead, secondRead)
    }

    @Test
    fun `stored value with another type resets to the default and is removed`() {
        val preferences = context.getSharedPreferences("preference_wrong_type_test", Context.MODE_PRIVATE)

        preferences.edit().putString("int_key", "not an int").apply()
        val wrongTypeStore = AndroidPreferenceStore(preferences)

        val value = wrongTypeStore.getInt("int_key", 7).get()

        assertEquals(7, value)
        assertFalse(preferences.contains("int_key"))
    }

    @Test
    fun `wrong string and string set values reset to defaults and are removed`() {
        val fake = FakeSharedPreferences()
        val store = AndroidPreferenceStore(fake)

        fake.edit().putInt("string_key", 5).apply()
        fake.edit().putString("string_set_key", "not a set").apply()

        assertEquals("default", store.getString(key = "string_key", defaultValue = "default").get())
        assertEquals(setOf("default"), store.getStringSet("string_set_key", setOf("default")).get())
        assertFalse(fake.contains("string_key"))
        assertFalse(fake.contains("string_set_key"))
    }

    @Test
    fun `written values persist across a new store for the same file`() {
        val raw = context.getSharedPreferences("preference_persistence_test", Context.MODE_PRIVATE)

        raw.edit().clear().apply()
        val first = AndroidPreferenceStore(raw)

        first.getInt("value", 0).set(42)
        val second =
            AndroidPreferenceStore(
                context.getSharedPreferences("preference_persistence_test", Context.MODE_PRIVATE),
            )

        assertEquals(42, second.getInt("value", 0).get())
    }

    @Test
    fun `writeAll persists all supported types`() {
        val values =
            mapOf(
                "boolean" to PreferenceValue.BooleanValue(true),
                "int" to PreferenceValue.IntValue(1),
                "long" to PreferenceValue.LongValue(2L),
                "float" to PreferenceValue.FloatValue(1.5f),
                "string" to PreferenceValue.StringValue("text"),
                "set" to PreferenceValue.StringSetValue(setOf("a")),
            )

        store.writeAll(values)

        assertEquals(true, store.getBoolean("boolean", false).get())
        assertEquals(1, store.getInt("int", 0).get())
        assertEquals(2L, store.getLong("long", 0L).get())
        assertEquals(1.5f, store.getFloat("float", 0f).get())
        assertEquals("text", store.getString(key = "string", defaultValue = "").get())
        assertEquals(setOf("a"), store.getStringSet("set", emptySet()).get())

        store.removeAll(setOf("boolean", "missing"))

        assertFalse(store.getAll().containsKey("boolean"))
        assertEquals("text", store.getString(key = "string", defaultValue = "").get())
        store.removeAll(emptySet())
        assertTrue(store.getAll().containsKey("string"))
    }

    @Test
    fun `clear removes every stored key`() {
        store.getInt("one", 0).set(1)
        store.getString(key = "two", defaultValue = "").set("value")

        store.clear()

        assertTrue(store.getAll().isEmpty())
    }

    @Test
    fun `preference helpers toggle and change sets`() {
        val booleanPreference = store.getBoolean("flag", false)
        val setPreference = store.getStringSet("set", emptySet())

        assertEquals(true, booleanPreference.toggle())
        setPreference += "a"
        setPreference += listOf("b", "c")
        setPreference -= "b"
        setPreference -= setOf("c")

        assertTrue(booleanPreference.get())
        assertEquals(setOf("a"), setPreference.get())
    }

    @Test
    fun `getAndSet stores the block result computed from the current value`() {
        val preference = store.getInt("counter", 0)

        preference.set(4)
        var observed: Int? = null
        val result =
            preference.getAndSet { current ->
                observed = current
                current + 3
            }

        assertEquals(4, observed)
        assertEquals(Unit, result)
        assertEquals(7, preference.get())
        assertEquals(7, store.getAll()["counter"])
    }
}
